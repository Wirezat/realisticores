package de.wirezat.realisticores.mafic;

import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.ValueNoise;
import java.util.Optional;

/** Decides the outline, the floor and the layers of an intrusion at a block; pure, without world access. */
public final class IntrusionShape {
    private static final long EDGE_SALT = 0x4D4146454447L;
    private static final long WAVE_SALT = 0x4D414657415645L;
    private static final long VEIN_SALT = 0x4D41465645494EL;
    private static final int CACHE = 256;

    private final MaficParams params;
    private final Memo<Site, Vein[]> veins = new Memo<>(CACHE);

    /**
     * One column of an intrusion.
     *
     * @param floorY Y of the floor
     * @param roofY Y of the roof
     * @param wobble shift of the layer boundaries above the sulfide in blocks
     * @param veinDepth deepest reach of a vein below the floor in blocks, 0 without a vein
     */
    public record Column(double floorY, double roofY, double wobble, double veinDepth) {
    }

    private record Vein(double x, double z, double cos, double sin) {
    }

    /**
     * Creates the shape rule.
     *
     * @param params generation settings
     */
    public IntrusionShape(MaficParams params) {
        this.params = params;
    }

    /**
     * Measures an intrusion at a column.
     *
     * @param intrusion the intrusion
     * @param x world X
     * @param z world Z
     * @return the column, empty outside the outline
     */
    public Optional<Column> column(Intrusion intrusion, int x, int z) {
        Site site = intrusion.site();
        MaficParams.BodyParams body = params.body();
        double dx = x - site.x();
        double dz = z - site.z();
        double u = dx * intrusion.cos() + dz * intrusion.sin();
        double v = -dx * intrusion.sin() + dz * intrusion.cos();
        double narrow = body.edgeNoise() * (ValueNoise.sample2(site.salt() ^ EDGE_SALT, x, z, body.edgeWavelength())
                + 1.0) / 2.0;
        double edge = Math.hypot(u / site.radius(), v / (site.radius() * site.aspect())) / (1.0 - narrow);
        if (edge > 1.0) {
            return Optional.empty();
        }
        double wobble = body.waviness() * ValueNoise.sample2(site.salt() ^ WAVE_SALT, x, z,
                body.wavinessWavelength());
        return Optional.of(new Column(intrusion.bottom() + intrusion.depth() * edge * edge,
                intrusion.rim() + body.roof() * (1.0 - edge * edge), wobble, veinDepth(site, dx, dz)));
    }

    /**
     * Names the layer of a block.
     *
     * @param intrusion the intrusion
     * @param column result of {@link #column} for the block's column
     * @param y world Y
     * @return the layer; {@code HOST} above the roof and below the floor outside a vein
     */
    public Zone zone(Intrusion intrusion, Column column, int y) {
        MaficParams.LayerParams l = params.layers();
        double depth = intrusion.depth();
        double floor = y - column.floorY();
        if (y >= column.roofY()) {
            return Zone.HOST;
        }
        if (floor < 0.0) {
            return floor > -column.veinDepth() ? Zone.VEIN : Zone.HOST;
        }
        if (floor < sulfideTop(intrusion)) {
            return Zone.SULFIDE;
        }
        double h = height(intrusion, column, y);
        if (inLayer(h, l.chromititeLow() * depth) || inLayer(h, l.chromititeHigh() * depth)) {
            return Zone.CHROMITITE;
        }
        if (h < l.peridotite() * depth) {
            return Zone.PERIDOTITE;
        }
        if (inLayer(h, l.reef() * depth)) {
            return Zone.REEF;
        }
        if (h < l.norite() * depth) {
            return Zone.NORITE;
        }
        return inLayer(h, l.magnetititeLow() * depth) || inLayer(h, l.magnetititeHigh() * depth)
                ? Zone.MAGNETITITE : Zone.GABBRO;
    }

    /**
     * Tells whether a block lies below the platinum reef.
     *
     * @param intrusion the intrusion
     * @param column result of {@link #column} for the block's column
     * @param y world Y
     * @return true below the reef
     */
    public boolean belowReef(Intrusion intrusion, Column column, int y) {
        return height(intrusion, column, y) < params.layers().reef() * intrusion.depth();
    }

    /**
     * Gives the thickness of the massive sulfide.
     *
     * @param intrusion the intrusion
     * @return thickness in blocks, at least 1
     */
    public double sulfideTop(Intrusion intrusion) {
        return Math.max(1.0, params.layers().sulfide() * intrusion.depth());
    }

    /**
     * Gives the height above the floor that decides the layer, with the waves of the boundaries.
     *
     * @param intrusion the intrusion
     * @param column the column
     * @param y world Y
     * @return height in blocks, never below the top of the sulfide for blocks above it
     */
    private double height(Intrusion intrusion, Column column, int y) {
        return Math.max(sulfideTop(intrusion), y - column.floorY() + column.wobble());
    }

    /**
     * Tells whether a height falls into an ore layer.
     *
     * @param h height above the floor in blocks
     * @param base bottom of the layer in blocks above the floor
     * @return true inside the layer
     */
    private boolean inLayer(double h, double base) {
        return h >= base && h < base + params.layers().thickness();
    }

    /**
     * Gives the deepest reach of the veins below the floor at a column.
     *
     * @param site the site
     * @param dx X offset from the centre
     * @param dz Z offset from the centre
     * @return depth in blocks, 0 beside all veins
     */
    private double veinDepth(Site site, double dx, double dz) {
        MaficParams.VeinParams v = params.veins();
        double deepest = 0.0;
        for (Vein vein : veins.get(site, this::veins)) {
            double along = ((dx - vein.x()) * vein.cos() + (dz - vein.z()) * vein.sin()) / (v.length() / 2.0);
            double across = -(dx - vein.x()) * vein.sin() + (dz - vein.z()) * vein.cos();
            if (Math.abs(across) < v.halfWidth() && Math.abs(along) < 1.0) {
                deepest = Math.max(deepest, v.depth() * (1.0 - along * along));
            }
        }
        return deepest;
    }

    /**
     * Lays out the veins of a site, spread around the centre.
     *
     * @param site the site
     * @return middle and strike of each vein, relative to the centre
     */
    private Vein[] veins(Site site) {
        int count = params.veins().count();
        Vein[] result = new Vein[count];
        for (int i = 0; i < count; i++) {
            SplitMix64 rng = new SplitMix64(SplitMix64.hash(site.salt() ^ VEIN_SALT, i, 0));
            double bearing = (i + rng.nextDouble() * 0.6) / count * 2.0 * Math.PI;
            double distance = site.radius() * (0.2 + 0.5 * rng.nextDouble());
            double strike = rng.nextDouble() * Math.PI;
            result[i] = new Vein(Math.cos(bearing) * distance, Math.sin(bearing) * distance, Math.cos(strike),
                    Math.sin(strike));
        }
        return result;
    }
}
