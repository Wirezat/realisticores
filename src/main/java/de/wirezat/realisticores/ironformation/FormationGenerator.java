package de.wirezat.realisticores.ironformation;

import de.wirezat.realisticores.worldgen.Cells;
import de.wirezat.realisticores.worldgen.CratonMask;
import de.wirezat.realisticores.worldgen.Fault;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.VeinBody;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Derives at most one iron formation per grid cell from the world seed, the cratons and the terrain. */
public final class FormationGenerator {
    private static final long SALT = 0x4952464F524D41L;
    private static final int CACHE_LIMIT = 16384;
    private static final int WORLD_TOP = 320;
    private static final double FAULT_SPREAD = 0.4;
    private static final double OUTCROP_STEP = 4.0;

    private final IronFormationParams params;
    private final CratonMask craton;
    private final Memo<CellKey, Optional<Formation>> cells = new Memo<>(CACHE_LIMIT);
    private final Memo<Formation, List<TrailPoint>> points = new Memo<>(CACHE_LIMIT);

    private record CellKey(long seed, int x, int z) {
    }

    /**
     * Creates a generator.
     *
     * @param params formation settings
     * @param craton where old continental crust lies
     */
    public FormationGenerator(IronFormationParams params, CratonMask craton) {
        this.params = params;
        this.craton = craton;
    }

    /**
     * Gives the formation of one grid cell, measuring the terrain on first use.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return the formation, empty off craton, by chance or in too steep terrain
     */
    public Optional<Formation> formationAt(long seed, TerrainProbe probe, int cellX, int cellZ) {
        return cells.get(new CellKey(seed, cellX, cellZ), key -> build(seed, probe, cellX, cellZ));
    }

    /**
     * Rolls a formation and anchors its layer at the mean ground height along its strike line.
     *
     * @return the formation, or empty if the cell holds none
     */
    private Optional<Formation> build(long seed, TerrainProbe probe, int cellX, int cellZ) {
        SplitMix64 rng = new SplitMix64(SplitMix64.hash(seed ^ SALT, cellX, cellZ));
        if (rng.nextDouble() >= params.chance()) {
            return Optional.empty();
        }
        int x = Cells.center(rng, cellX, params.cellSize(), params.jitter());
        int z = Cells.center(rng, cellZ, params.cellSize(), params.jitter());
        if (!craton.contains(seed, x, z)) {
            return Optional.empty();
        }
        double strike = rng.nextDouble() * Math.PI;
        int length = params.length().pick(rng);
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        long sum = 0;
        for (int i = 0; i < params.anchorSamples(); i++) {
            double along = length * ((double) i / (params.anchorSamples() - 1) - 0.5);
            int height = probe.terrainHeight(x + (int) Math.round(along * Math.cos(strike)),
                    z + (int) Math.round(along * Math.sin(strike)));
            min = Math.min(min, height);
            max = Math.max(max, height);
            sum += height;
        }
        if (max - min > params.maxRelief()) {
            return Optional.empty();
        }
        double dip = Math.toRadians(params.dip().pick(rng));
        int iron = params.iron().pick(rng);
        int manganese = rng.nextDouble() < params.manganeseChance() ? params.manganese().pick(rng) : 0;
        int footwall = params.footwall().pick(rng);
        int hanging = params.hanging().pick(rng);
        List<Fault> faults = new ArrayList<>();
        for (int i = rng.nextInt(0, params.maxFaults()); i > 0; i--) {
            double distance = rng.nextDouble(-FAULT_SPREAD, FAULT_SPREAD) * length;
            double size = params.faultThrow().pick(rng);
            faults.add(new Fault(Math.cos(strike), Math.sin(strike), distance, rng.nextDouble() < 0.5 ? size : -size));
        }
        int topY = (int) Math.round((double) sum / params.anchorSamples());
        return Optional.of(new Formation(x, z, strike, length, dip, topY, iron, manganese, footwall, hanging,
                List.copyOf(faults), rng.nextLong()));
    }

    /**
     * Gives how far the layers of a formation can reach up the dip from the strike line.
     *
     * @param formation the formation
     * @return horizontal distance in blocks
     */
    private double upDip(Formation formation) {
        double sink = formation.faults().stream().mapToDouble(f -> Math.max(0.0, -f.offset())).sum();
        return (params.maxRelief() + (formation.iron() + formation.footwall()) / Math.cos(formation.dip()) + sink)
                / Math.tan(formation.dip());
    }

    /**
     * Gives how far the layers of a formation can reach down the dip from the strike line.
     *
     * @param formation the formation
     * @return horizontal distance in blocks down to the bottom of the deposit
     */
    private double downDip(Formation formation) {
        double lift = formation.faults().stream().mapToDouble(f -> Math.max(0.0, f.offset())).sum();
        return (formation.topY() - (params.pinchOutY() - VeinBody.FRAY) + lift) / Math.tan(formation.dip());
    }

    /**
     * Tells whether a formation may touch a block rectangle, comparing both in the formation's own directions.
     *
     * @param formation the formation
     * @param minX west edge in blocks
     * @param minZ north edge in blocks
     * @param maxX east edge in blocks
     * @param maxZ south edge in blocks
     * @return true if the rectangle overlaps the stretch along strike and down the dip that the layers can reach
     */
    boolean reaches(Formation formation, int minX, int minZ, int maxX, int maxZ) {
        double cos = Math.cos(formation.strike());
        double sin = Math.sin(formation.strike());
        double lowAlong = Double.MAX_VALUE;
        double highAlong = -Double.MAX_VALUE;
        double lowDip = Double.MAX_VALUE;
        double highDip = -Double.MAX_VALUE;
        for (int corner = 0; corner < 4; corner++) {
            double dx = (corner % 2 == 0 ? minX : maxX + 1) - formation.x();
            double dz = (corner < 2 ? minZ : maxZ + 1) - formation.z();
            double along = dx * cos + dz * sin;
            double dip = -dx * sin + dz * cos;
            lowAlong = Math.min(lowAlong, along);
            highAlong = Math.max(highAlong, along);
            lowDip = Math.min(lowDip, dip);
            highDip = Math.max(highDip, dip);
        }
        return highAlong >= -formation.length() / 2.0 && lowAlong <= formation.length() / 2.0
                && highDip >= -upDip(formation) && lowDip <= downDip(formation);
    }

    /**
     * Places the pan trail sources on the outcrop belt of a formation.
     *
     * @param formation the formation
     * @param probe reader for the original terrain
     * @return one source every {@code trailSpacing} blocks along strike, each where the top of the iron layer meets
     *         the ground, on the strike line if it never does
     */
    public List<TrailPoint> trailPoints(Formation formation, TerrainProbe probe) {
        int spacing = params.trailSpacing();
        int count = Math.max(1, formation.length() / spacing);
        double cos = Math.cos(formation.strike());
        double sin = Math.sin(formation.strike());
        List<TrailPoint> points = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double along = (i + 0.5) * formation.length() / count - formation.length() / 2.0;
            double outcrop = 0.0;
            for (double dip = -upDip(formation); dip <= downDip(formation); dip += OUTCROP_STEP) {
                int x = formation.x() + (int) Math.round(along * cos - dip * sin);
                int z = formation.z() + (int) Math.round(along * sin + dip * cos);
                if (FormationShape.ironTop(formation, along, dip) <= probe.terrainHeight(x, z)) {
                    outcrop = dip;
                    break;
                }
            }
            points.add(new TrailPoint(formation.x() + (int) Math.round(along * cos - outcrop * sin),
                    formation.z() + (int) Math.round(along * sin + outcrop * cos), spacing / 2.0,
                    formation.manganese() > 0));
        }
        return points;
    }

    /**
     * Lists the pan trail sources of the formations that may touch a block rectangle.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param minX west edge in blocks
     * @param minZ north edge in blocks
     * @param maxX east edge in blocks
     * @param maxZ south edge in blocks
     * @return trail sources of those formations
     */
    public List<TrailPoint> trailPointsNear(long seed, TerrainProbe probe, int minX, int minZ, int maxX, int maxZ) {
        return formationsNear(seed, probe, minX, minZ, maxX, maxZ).stream()
                .flatMap(formation -> knownTrailPoints(formation, probe).stream()).toList();
    }

    /**
     * Gives the pan trail sources of a formation, measuring them on first use.
     *
     * @param formation the formation
     * @param probe reader for the original terrain
     * @return its trail sources
     */
    public List<TrailPoint> knownTrailPoints(Formation formation, TerrainProbe probe) {
        return points.get(formation, key -> trailPoints(key, probe));
    }

    /**
     * Lists the formations that may touch a block rectangle.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param minX west edge in blocks
     * @param minZ north edge in blocks
     * @param maxX east edge in blocks
     * @param maxZ south edge in blocks
     * @return formations whose layers may reach into the rectangle
     */
    public List<Formation> formationsNear(long seed, TerrainProbe probe, int minX, int minZ, int maxX, int maxZ) {
        double tan = Math.tan(Math.toRadians(params.dip().min()));
        double deepest = (WORLD_TOP - (params.pinchOutY() - VeinBody.FRAY)
                + params.maxFaults() * params.faultThrow().max()) / tan;
        double most = Math.hypot(params.length().max() / 2.0, deepest);
        List<Formation> result = new ArrayList<>();
        Cells.around(minX, minZ, maxX, maxZ, most, params.cellSize(), (cellX, cellZ) ->
                formationAt(seed, probe, cellX, cellZ).filter(f -> reaches(f, minX, minZ, maxX, maxZ))
                        .ifPresent(result::add));
        return result;
    }

    /**
     * Finds the formation whose belt centre is nearest to a position, searching the cells ring by ring.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param x world X
     * @param z world Z
     * @param limit search limit in blocks
     * @return the nearest formation, empty if none lies within the limit
     */
    public Optional<Formation> nearest(long seed, TerrainProbe probe, int x, int z, int limit) {
        int cell = params.cellSize();
        int originX = Math.floorDiv(x, cell);
        int originZ = Math.floorDiv(z, cell);
        Formation best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int ring = 0; ring <= limit / cell + 1; ring++) {
            if (best != null && bestDistance <= (ring - 1) * (double) cell) {
                break;
            }
            for (int cellX = originX - ring; cellX <= originX + ring; cellX++) {
                for (int cellZ = originZ - ring; cellZ <= originZ + ring; cellZ++) {
                    if (Math.max(Math.abs(cellX - originX), Math.abs(cellZ - originZ)) != ring) {
                        continue;
                    }
                    Optional<Formation> found = formationAt(seed, probe, cellX, cellZ);
                    if (found.isPresent() && Math.hypot(found.get().x() - x, found.get().z() - z) < bestDistance) {
                        best = found.get();
                        bestDistance = Math.hypot(best.x() - x, best.z() - z);
                    }
                }
            }
        }
        return bestDistance <= limit ? Optional.ofNullable(best) : Optional.empty();
    }

    /**
     * Finds the formation whose strike line passes nearest to a position.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param x world X
     * @param z world Z
     * @param limit search limit in blocks
     * @return the formation, empty if no strike line comes within the limit
     */
    public Optional<Formation> formationAlong(long seed, TerrainProbe probe, int x, int z, int limit) {
        List<Formation> found = new ArrayList<>();
        Cells.around(x, z, x, z, limit + params.length().max() / 2.0, params.cellSize(), (cellX, cellZ) ->
                formationAt(seed, probe, cellX, cellZ).ifPresent(found::add));
        return found.stream().filter(formation -> strikeDistance(formation, x, z) <= limit)
                .min(Comparator.comparingDouble(formation -> strikeDistance(formation, x, z)));
    }

    /**
     * Measures the distance of a position from the strike line of a formation.
     *
     * @param formation the formation
     * @param x world X
     * @param z world Z
     * @return distance from the nearest point of the line in blocks
     */
    private static double strikeDistance(Formation formation, int x, int z) {
        double cos = Math.cos(formation.strike());
        double sin = Math.sin(formation.strike());
        double dx = x - formation.x();
        double dz = z - formation.z();
        double half = formation.length() / 2.0;
        double along = Math.clamp(dx * cos + dz * sin, -half, half);
        return Math.hypot(dx - along * cos, dz - along * sin);
    }
}
