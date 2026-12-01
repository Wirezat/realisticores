package de.wirezat.realisticores.evaporite;

import de.wirezat.realisticores.worldgen.Fault;
import de.wirezat.realisticores.worldgen.IntRange;
import de.wirezat.realisticores.worldgen.NoiseRank;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.ValueNoise;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Lays out the zones of an evaporite basin: the layered sequence, salt domes with cap rock and emerald veins. */
public final class EvaporiteShape {
    private static final long COVER_SALT = 0x45564331L;
    private static final long CARBONATE_SALT = 0x45564332L;
    private static final long SULFATE_SALT = 0x45564333L;
    private static final long LAYER_SALT = 0x45564334L;
    private static final long POTASH_SALT = 0x45564335L;
    private static final long SHALE_SALT = 0x45564336L;
    private static final long STREAK_SALT = 0x45564337L;
    private static final long DOME_EDGE_SALT = 0x45564338L;
    private static final long VEIN_SALT = 0x45564339L;
    private static final long WIDTH_SALT = 0x4556433AL;
    private static final double DOME_EDGE = 0.1;
    private static final double DOME_EDGE_WAVELENGTH = 10.0;
    private static final double VEIN_SHIFT = 0.8;
    private static final double VEIN_WAVELENGTH = 16.0;

    private final EvaporiteParams params;

    /**
     * Creates the rule.
     *
     * @param params generation settings
     */
    public EvaporiteShape(EvaporiteParams params) {
        this.params = params;
    }

    /**
     * Bounds of the sequence in one column; each bottom is the Y just below its layer.
     *
     * @param top Y of the top of the sequence, the top of the potash or salt
     * @param potashBottom Y below the potash layer
     * @param saltBottom Y below the rock salt
     * @param sulfateBottom Y below the anhydrite
     * @param carbonateBottom Y below the calcite base
     * @param shaleTop Y of the top of the black shale, equal to {@code top} without shale
     */
    public record Layers(int top, int potashBottom, int saltBottom, int sulfateBottom, int carbonateBottom,
            int shaleTop) {
    }

    /**
     * Lays out the sequence of a column as a flat bowl under the basin datum, thinned towards the rim.
     *
     * @param b the basin
     * @param x world X
     * @param z world Z
     * @return the layer bounds, empty outside the basin
     */
    public Optional<Layers> layers(Evaporite b, int x, int z) {
        double factor = taper(b.edge(x, z, params.basin()));
        if (factor <= 0.0) {
            return Optional.empty();
        }
        EvaporiteParams.LayerParams l = params.layers();
        int top = b.datum() - pick(params.basin().cover(), b.seed() ^ COVER_SALT, x, z);
        if (b.foldAmplitude() > 0.0) {
            top += (int) Math.round(b.foldAmplitude() * Math.sin(b.across(x, z) / b.foldWavelength() * 2.0 * Math.PI));
        }
        int potash = b.edge(x, z, params.basin()) <= l.potashReach() ? thick(l.potash(), b, POTASH_SALT, x, z, factor)
                : 0;
        int potashBottom = top - potash;
        int saltBottom = potashBottom - thick(l.salt(), b, LAYER_SALT, x, z, factor);
        int sulfateBottom = saltBottom - thick(l.sulfate(), b, SULFATE_SALT, x, z, factor);
        int carbonateBottom = sulfateBottom - thick(l.carbonate(), b, CARBONATE_SALT, x, z, factor);
        int shaleTop = b.folded() ? top + thick(l.blackShale(), b, SHALE_SALT, x, z, factor) : top;
        return Optional.of(new Layers(top, potashBottom, saltBottom, sulfateBottom, carbonateBottom, shaleTop));
    }

    /**
     * Gives the zone of one block.
     *
     * @param b the basin
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @param surfaceY top solid block of the column
     * @param dry true if the surface biome of the column is dry
     * @return the zone, empty outside every zone
     */
    public Optional<Zone> zone(Evaporite b, int x, int y, int z, int surfaceY, boolean dry) {
        return column(b, x, z, surfaceY, dry).zone(y);
    }

    /**
     * Prepares the zones of one column so each block is a cheap lookup.
     *
     * @param b the basin
     * @param x world X
     * @param z world Z
     * @param surfaceY top solid block of the column
     * @param dry true if the surface biome of the column is dry
     * @return the column
     */
    public Column column(Evaporite b, int x, int z, int surfaceY, boolean dry) {
        Layers layers = layers(b, x, z).orElse(null);
        List<DomeColumn> domes = new ArrayList<>();
        EvaporiteParams.DomeParams d = params.domes();
        for (SaltDome dome : b.domes()) {
            double distance = Math.hypot(x - dome.x(), z - dome.z());
            if (distance > dome.radius() * (1.0 + DOME_EDGE)) {
                continue;
            }
            Optional<Layers> foot = layers(b, dome.x(), dome.z());
            if (foot.isEmpty()) {
                continue;
            }
            boolean glacier = dome.glacier() && dry;
            int head = glacier ? surfaceY : Math.min(surfaceY - dome.topDepth(), surfaceY - dome.cap() - 1);
            domes.add(new DomeColumn(dome, distance, foot.get().saltBottom() + 1, head, glacier));
        }
        int vein = 0;
        if (b.folded() && layers != null) {
            for (Fault fault : b.faults()) {
                vein = Math.max(vein, vein(b, fault, x, z));
            }
        }
        return new Column(b, x, z, surfaceY, layers, List.copyOf(domes), vein);
    }

    /** One dome as seen from a column. */
    private record DomeColumn(SaltDome dome, double distance, int base, int head, boolean glacier) {
    }

    /** The zones of one column. */
    public final class Column {
        private final Evaporite b;
        private final int x;
        private final int z;
        private final int surfaceY;
        private final Layers layers;
        private final List<DomeColumn> domes;
        private final int vein;

        /**
         * Creates the column.
         *
         * @param b the basin
         * @param x world X
         * @param z world Z
         * @param surfaceY top solid block
         * @param layers layer bounds, null outside the basin
         * @param domes domes that may reach the column
         * @param vein 2 inside an emerald vein, 1 in its halo, 0 elsewhere
         */
        private Column(Evaporite b, int x, int z, int surfaceY, Layers layers, List<DomeColumn> domes, int vein) {
            this.b = b;
            this.x = x;
            this.z = z;
            this.surfaceY = surfaceY;
            this.layers = layers;
            this.domes = domes;
            this.vein = vein;
        }

        /**
         * Gives the highest Y any zone of the column reaches.
         *
         * @return top Y, below the world when the column has no zone
         */
        public int top() {
            int top = layers == null ? Integer.MIN_VALUE : layers.shaleTop();
            for (DomeColumn d : domes) {
                top = Math.max(top, Math.min(surfaceY, d.head() + (d.glacier() ? 0 : d.dome().cap())));
            }
            return top;
        }

        /**
         * Gives the top of the cap rock over the column.
         *
         * @return Y of the highest cap rock block a dome head carries here, below the world without one
         */
        public int capTop() {
            int top = Integer.MIN_VALUE;
            for (DomeColumn d : domes) {
                if (!d.glacier() && d.distance() <= d.dome().radius()) {
                    top = Math.max(top, Math.min(surfaceY, d.head() + d.dome().cap()));
                }
            }
            return top;
        }

        /**
         * Gives the lowest Y any zone of the column reaches.
         *
         * @return bottom Y
         */
        public int bottom() {
            int bottom = layers == null ? Integer.MAX_VALUE : layers.carbonateBottom() + 1;
            for (DomeColumn d : domes) {
                bottom = Math.min(bottom, d.base());
            }
            return bottom;
        }

        /**
         * Gives the zone of one block of the column.
         *
         * @param y world Y
         * @return the zone, empty outside every zone
         */
        public Optional<Zone> zone(int y) {
            for (DomeColumn d : domes) {
                Optional<Zone> zone = dome(d, y);
                if (zone.isPresent()) {
                    return zone;
                }
            }
            int cover = surfaceY - params.basin().cover().min();
            if (layers == null || y > layers.shaleTop() || y <= layers.carbonateBottom()) {
                return Optional.empty();
            }
            if (y > layers.top()) {
                if (y > cover + params.layers().blackShale().max()) {
                    return Optional.empty();
                }
                return Optional.of(vein == 2 ? Zone.EMERALD_VEIN : vein == 1 ? Zone.VEIN_HALO : Zone.BLACK_SHALE);
            }
            if (y > cover) {
                return Optional.empty();
            }
            return Optional.of(y > layers.potashBottom() ? Zone.POTASH : y > layers.saltBottom() ? Zone.SALT
                    : y > layers.sulfateBottom() ? Zone.SULFATE : Zone.CARBONATE);
        }

        /**
         * Gives the zone of one block in a dome or its cap rock.
         *
         * @param d the dome
         * @param y world Y
         * @return the zone, empty outside the dome
         */
        private Optional<Zone> dome(DomeColumn d, int y) {
            if (y < d.base() || y > surfaceY) {
                return Optional.empty();
            }
            double t = Math.min(1.0, (y - d.base()) / (double) Math.max(1, d.head() - d.base()));
            double edge = 1.0 + DOME_EDGE * ValueNoise.sample2(b.seed() ^ DOME_EDGE_SALT, x + y, z,
                    DOME_EDGE_WAVELENGTH);
            if (d.distance() > d.dome().radius() * width(t) * edge) {
                return Optional.empty();
            }
            if (y <= d.head()) {
                double streak = SplitMix64.unit(SplitMix64.hash(SplitMix64.hash(b.seed() ^ STREAK_SALT, x, y), z, 0));
                return Optional.of(streak < params.domes().potashStreaks() ? Zone.DOME_POTASH : Zone.DOME_SALT);
            }
            if (d.glacier() || y > d.head() + d.dome().cap()) {
                return Optional.empty();
            }
            double level = (y - d.head()) / (double) d.dome().cap();
            return Optional.of(level <= 0.5 ? Zone.CAP_ANHYDRITE : level <= 0.75 ? Zone.CAP_GYPSUM : Zone.CAP_CALCITE);
        }
    }

    /**
     * Gives the width of a dome at a relative height: a stem that widens into a mushroom head with an overhang.
     *
     * @param t relative height, 0 at the foot and 1 at the head
     * @return radius as a share of the head radius
     */
    public double width(double t) {
        EvaporiteParams.DomeParams d = params.domes();
        double u = Math.min(1.0, Math.max(0.0, (t - (1.0 - d.headShare())) / d.headShare()));
        return d.stem() + (1.0 - d.stem()) * u * u * (3.0 - 2.0 * u);
    }

    /**
     * Tells whether a column lies in an emerald vein of a fault or in its pyrite halo.
     *
     * @param b the basin
     * @param fault the fault, relative to the basin centre
     * @param x world X
     * @param z world Z
     * @return 2 inside the vein, 1 in the halo, 0 elsewhere
     */
    private int vein(Evaporite b, Fault fault, int x, int z) {
        double dx = x - b.x();
        double dz = z - b.z();
        double along = -dx * fault.normalZ() + dz * fault.normalX();
        double shift = VEIN_SHIFT * ValueNoise.sample2(b.seed() ^ VEIN_SALT, along, 0.0, VEIN_WAVELENGTH);
        double distance = Math.abs(fault.side(dx, dz) - shift);
        IntRange w = params.emerald().veinWidth();
        int span = w.max() - w.min() + 1;
        double width = w.clamp(w.min() + (int) (NoiseRank.rank(b.seed() ^ WIDTH_SALT, along, 0.0, VEIN_WAVELENGTH)
                * span));
        return distance < width / 2.0 ? 2 : distance < width / 2.0 + 1.0 ? 1 : 0;
    }

    /**
     * Gives the factor on all layer thicknesses.
     *
     * @param edge relative distance from the centre
     * @return 1 up to {@code taperFrom}, then falling linearly to 0 at the rim
     */
    private double taper(double edge) {
        double from = params.basin().taperFrom();
        return edge <= from ? 1.0 : edge >= 1.0 ? 0.0 : (1.0 - edge) / (1.0 - from);
    }

    /**
     * Gives the thickness of a layer in a column.
     *
     * @param range thickness at the centre
     * @param b the basin
     * @param salt noise salt of the layer
     * @param x world X
     * @param z world Z
     * @param factor taper factor
     * @return the thickness in blocks, rounded
     */
    private int thick(IntRange range, Evaporite b, long salt, int x, int z, double factor) {
        return Math.max(0, (int) Math.round(pick(range, b.seed() ^ salt, x, z) * factor));
    }

    /**
     * Picks a whole number from a range by smooth noise, so neighbouring columns mostly agree.
     *
     * @param range the range
     * @param seed noise seed
     * @param x world X
     * @param z world Z
     * @return value in the range
     */
    private int pick(IntRange range, long seed, int x, int z) {
        int span = range.max() - range.min() + 1;
        return range.clamp(range.min() + (int) (NoiseRank.rank(seed, x, z, params.layers().wavelength()) * span));
    }
}
