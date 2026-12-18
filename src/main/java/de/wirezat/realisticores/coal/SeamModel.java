package de.wirezat.realisticores.coal;

import de.wirezat.realisticores.worldgen.Fault;
import de.wirezat.realisticores.worldgen.IntRange;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.ValueNoise;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Computes the rock layers of coal basins column by column. */
public final class SeamModel {
    private static final int WAVE_SALT = 10;
    private static final int FAULT_SALT = 20;
    private static final int THICKNESS_SALT = 100;
    private static final int SPLIT_SALT = 200;
    private static final int HULL_SALT = 300;
    private static final int HULL_NOISES = 8;
    private static final int SAND_SALT = 500;
    private static final int BANK_SALT = 600;
    private static final long OUTCROP_SALT = 0x434F414C4F555443L;

    private final CoalParams params;

    /**
     * Creates a model.
     *
     * @param params generation settings
     */
    public SeamModel(CoalParams params) {
        this.params = params;
    }

    /**
     * Gives the layers of the basin a column lies in.
     *
     * @param basins basins that may reach the column
     * @param x world X of the column
     * @param z world Z of the column
     * @return the layers of the nearest basin, empty outside all basins or where no seam exists
     */
    public Optional<SeamColumn> column(List<ResolvedBasin> basins, int x, int z) {
        ResolvedBasin nearest = null;
        double edge = 1.0;
        for (ResolvedBasin basin : basins) {
            double distance = basin.basin().edgeDistance(x, z, params.basin());
            if (distance < edge) {
                edge = distance;
                nearest = basin;
            }
        }
        if (nearest == null) {
            return Optional.empty();
        }
        List<Layer> claims = new ArrayList<>();
        double floor = floorY(nearest, x, z);
        List<BasinLayout.Seam> seams = nearest.layout().seams();
        for (int i = 0; i < seams.size(); i++) {
            claimSeam(claims, nearest, i, (int) Math.round(floor + seams.get(i).offset()), edge, x, z);
        }
        return claims.isEmpty() ? Optional.empty()
                : Optional.of(new SeamColumn(rank(nearest, edge), withoutOverlap(claims), edge, nearest.basin().seed(),
                        Math.sqrt(nearest.basin().longRadius() * nearest.basin().shortRadius())));
    }

    /**
     * Gives the height of the basin floor, which all seams of the basin follow.
     *
     * @param resolved the basin
     * @param x world X
     * @param z world Z
     * @return Y of the floor
     */
    public double floorY(ResolvedBasin resolved, double x, double z) {
        CoalParams.SeamParams s = params.seam();
        Basin basin = resolved.basin();
        BasinLayout layout = resolved.layout();
        double d = Math.min(1.0, basin.distance(x, z));
        double bowl = 1.0 - d * d;
        double y = resolved.datum() - layout.depth() * bowl
                + s.waveAmplitude() * noise(basin, WAVE_SALT, x, z, s.waveWavelength());
        if (layout.foldAmplitude() > 0.0) {
            y += layout.foldAmplitude() * bowl
                    * Math.sin(2.0 * Math.PI * basin.across(x, z) / layout.foldWavelength() + layout.foldPhase());
        }
        for (int i = 0; i < layout.faults().size(); i++) {
            Fault fault = layout.faults().get(i);
            double side = fault.side(x - basin.x(), z - basin.z())
                    + s.faultWaveAmplitude() * noise(basin, FAULT_SALT + i, x, z, s.faultWaveWavelength());
            if (side > 0.0) {
                y += fault.offset();
            }
        }
        return y;
    }

    /**
     * Checks whether a seam shows through the soil in a column.
     *
     * @param seed world seed
     * @param x world X of the column
     * @param z world Z of the column
     * @return true if the column is an outcrop
     */
    public boolean isOutcrop(long seed, int x, int z) {
        double wavelength = params.seam().outcropWavelength();
        return ValueNoise.sample2(seed ^ OUTCROP_SALT, x, z, wavelength) > params.seam().outcropThreshold();
    }

    /**
     * Gives the coal rank at a position of a basin.
     *
     * @param basin the basin
     * @param edge distance to the centre, 0 in the centre and 1 at the rim
     * @return the rank; folded basins hold anthracite in their core
     */
    private Rank rank(ResolvedBasin basin, double edge) {
        return switch (basin.type()) {
            case LIGNITE -> Rank.LIGNITE;
            case HARD_COAL -> Rank.HARD_COAL;
            case FOLDED -> edge < params.fold().coreShare() ? Rank.ANTHRACITE : Rank.HARD_COAL;
        };
    }

    /**
     * Adds one seam with its partings and host rocks to the claims of a column.
     *
     * @param claims claims of the column
     * @param resolved the basin
     * @param index index of the seam, 0 at the bottom
     * @param bottom Y of the seam floor
     * @param edge distance to the centre in basin units
     * @param x world X
     * @param z world Z
     */
    private void claimSeam(List<Layer> claims, ResolvedBasin resolved, int index, int bottom, double edge, int x,
            int z) {
        CoalParams.SeamParams s = params.seam();
        Basin basin = resolved.basin();
        double raw = resolved.layout().seams().get(index).thickness()
                * (s.thicknessBase() + s.thicknessNoise() * noise(basin, THICKNESS_SALT + index, x, z,
                        s.thicknessWavelength()))
                * Math.min(1.0, (1.0 - edge) / s.pinchOut());
        if (raw < s.minThickness()) {
            return;
        }
        boolean lignite = resolved.type() == BasinType.LIGNITE;
        int thickness = Math.max(1, (int) Math.round(raw));
        int top = bottom + thickness - 1;
        double split = noise(basin, SPLIT_SALT + index, x, z, s.splitWavelength());
        if (thickness >= 2 && split > s.splitThreshold()) {
            int parting = Math.min(s.maxParting(), 1 + (int) Math.floor((split - s.splitThreshold())
                    / (1.0 - s.splitThreshold()) * s.maxParting()));
            int lower = bottom + thickness / 2 - 1;
            top += parting;
            claims.add(new Layer(bottom, lower, Rock.SEAM));
            claims.add(new Layer(lower + 1, lower + parting, lignite ? Rock.MUDSTONE : Rock.SHALE));
            claims.add(new Layer(lower + parting + 1, top, Rock.SEAM));
        } else {
            claims.add(new Layer(bottom, top, Rock.SEAM));
        }
        CoalParams.RockParams r = params.rock();
        int salt = HULL_SALT + index * HULL_NOISES;
        if (lignite) {
            int roof = hull(basin, salt, x, z, r.roofMudstone());
            int floor = hull(basin, salt + 1, x, z, r.floorMudstone());
            claim(claims, top + 1, roof, Rock.MUDSTONE);
            claim(claims, bottom - floor, floor, Rock.MUDSTONE);
            claimSandstone(claims, basin, index, top + roof + 1, true, x, z);
            return;
        }
        int black = hull(basin, salt, x, z, r.blackShale());
        int roof = hull(basin, salt + 1, x, z, r.shale());
        int fireclay = hull(basin, salt + 2, x, z, r.fireclay());
        int floor = hull(basin, salt + 3, x, z, r.shale());
        boolean topmost = index == resolved.layout().seams().size() - 1;
        int bank = topmost && noise(basin, BANK_SALT, x, z, params.accessories().sandWavelength())
                > 1.0 - 2.0 * params.accessories().blackbandCover() ? 1 : 0;
        claim(claims, top + 1, bank, Rock.BLACKBAND);
        claim(claims, top + 1 + bank, black, Rock.BLACK_SHALE);
        claim(claims, top + 1 + bank + black, roof, Rock.SHALE);
        claim(claims, bottom - fireclay, fireclay, Rock.FIRECLAY);
        claim(claims, bottom - fireclay - floor, floor, Rock.SHALE);
        claimSandstone(claims, basin, index, top + 1 + bank + black + roof, false, x, z);
    }

    /**
     * Adds a sandstone lens above a seam where the sandstone noise allows one.
     *
     * @param claims claims of the column
     * @param basin the basin
     * @param index index of the seam
     * @param bottom Y of the lens floor
     * @param lignite true above lignite
     * @param x world X
     * @param z world Z
     */
    private void claimSandstone(List<Layer> claims, Basin basin, int index, int bottom, boolean lignite, int x,
            int z) {
        CoalParams.AccessoryParams a = params.accessories();
        if (noise(basin, SAND_SALT + index, x, z, a.sandWavelength()) <= 1.0 - 2.0 * a.sandCover()) {
            return;
        }
        int thickness = hull(basin, SAND_SALT + HULL_NOISES + index, x, z, lignite ? a.ligniteSand() : a.sand());
        claim(claims, bottom, thickness, Rock.SANDSTONE);
    }

    /**
     * Adds a layer to the claims, skipping empty ones.
     *
     * @param claims claims of the column
     * @param minY Y of the layer floor
     * @param height thickness in blocks
     * @param rock rock of the layer
     */
    private static void claim(List<Layer> claims, int minY, int height, Rock rock) {
        if (height > 0) {
            claims.add(new Layer(minY, minY + height - 1, rock));
        }
    }

    /**
     * Draws the thickness of a host rock from noise.
     *
     * @param basin the basin
     * @param salt salt of the rock
     * @param x world X
     * @param z world Z
     * @param range thinnest and thickest layer in blocks
     * @return thickness in blocks
     */
    private int hull(Basin basin, int salt, int x, int z, IntRange range) {
        double share = (noise(basin, salt, x, z, params.rock().wavelength()) + 1.0) / 2.0;
        int span = range.max() - range.min();
        return range.min() + Math.min(span, (int) (share * (span + 1)));
    }

    /**
     * Merges the claims of a column into layers; where claims overlap, the rock listed first in {@link Rock} wins.
     *
     * @param claims claims of the column
     * @return layers from bottom to top
     */
    private static List<Layer> withoutOverlap(List<Layer> claims) {
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;
        for (Layer claim : claims) {
            minY = Math.min(minY, claim.minY());
            maxY = Math.max(maxY, claim.maxY());
        }
        Rock[] rocks = new Rock[maxY - minY + 1];
        for (Layer claim : claims) {
            for (int y = claim.minY(); y <= claim.maxY(); y++) {
                Rock old = rocks[y - minY];
                if (old == null || claim.rock().ordinal() < old.ordinal()) {
                    rocks[y - minY] = claim.rock();
                }
            }
        }
        List<Layer> layers = new ArrayList<>();
        int start = 0;
        for (int i = 1; i <= rocks.length; i++) {
            if (i == rocks.length || rocks[i] != rocks[start]) {
                if (rocks[start] != null) {
                    layers.add(new Layer(minY + start, minY + i - 1, rocks[start]));
                }
                start = i;
            }
        }
        return layers;
    }

    /**
     * Samples the noise of a basin.
     *
     * @param basin the basin
     * @param salt salt of the noise
     * @param x world X
     * @param z world Z
     * @param wavelength size of the features in blocks
     * @return noise value in [-1, 1)
     */
    private static double noise(Basin basin, int salt, double x, double z, double wavelength) {
        return ValueNoise.sample2(SplitMix64.hash(basin.seed(), salt, 0), x, z, wavelength);
    }
}
