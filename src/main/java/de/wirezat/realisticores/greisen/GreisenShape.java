package de.wirezat.realisticores.greisen;

import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.ValueNoise;
import de.wirezat.realisticores.worldgen.VeinBody;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** The parts of a granite dome at a position: granite core, greisen cap, vein swarm above it and the skarn lens. */
public final class GreisenShape {
    public static final int BASE = -40;
    public static final int FRAY = 6;

    private static final double FRAY_WAVELENGTH = 9.0;
    private static final double STRIKE_SPREAD = 0.26;
    private static final double LENS_HALF_ALONG = 15.0;
    private static final double LENS_HALF_ACROSS = 10.0;
    private static final double LENS_HALF_HEIGHT = 4.0;
    private static final double LENS_HEIGHT_SHARE = 0.4;
    private static final double LENS_GAP = 10.0;
    public static final int LENS_REACH = (int) Math.ceil(LENS_GAP + 2.0 * LENS_HALF_ACROSS + LENS_HALF_ALONG);
    private static final double VEIN_SPREAD = 1.2;
    private static final int CACHE_LIMIT = 4096;
    private static final long VEIN_SALT = 0x5645494E53L;
    private static final long LENS_SALT = 0x4C454E53L;
    private static final long RIM_SALT = 0x52494DL;
    private static final double RIM_TAPER = 15.0;

    private final GreisenParams params;
    private final Memo<Long, List<Vein>> veins = new Memo<>(CACHE_LIMIT);
    private final Memo<Long, Lens> lenses = new Memo<>(CACHE_LIMIT);

    /**
     * A steep quartz vein standing on the dome.
     *
     * @param x world X of its centre
     * @param z world Z of its centre
     * @param cos cosine of its strike
     * @param sin sine of its strike
     * @param halfLength half its length along strike
     * @param halfWidth half its thickness
     * @param height how far it rises above the granite below it
     * @param slope horizontal shift across strike per block of height above the roof
     * @param seed seed of its swelling, frayed ends and ore shoots
     */
    record Vein(double x, double z, double cos, double sin, double halfLength, double halfWidth, int height,
            double slope, long seed) {
    }

    /**
     * The part of a dome at a position.
     *
     * @param zone the zone
     * @param shoot ore shoot factor on the ore shares, 1 outside the veins
     */
    public record Part(Zone zone, double shoot) {
    }

    /**
     * The skarn lens on the flank of a dome.
     *
     * @param x world X of its centre
     * @param y world Y of its centre
     * @param z world Z of its centre
     * @param cos cosine of the direction from the dome axis to the lens
     * @param sin sine of that direction
     */
    private record Lens(double x, double y, double z, double cos, double sin) {
    }

    /**
     * What one column of a dome holds, worked out once per column.
     *
     * @param dome the dome
     * @param r horizontal distance from the axis
     * @param top top Y of the granite, negative infinity outside its radius
     * @param base frayed base Y of the granite
     * @param cap thickness of the greisen cap in this column
     * @param veins veins that can cross this column
     * @param lens the dome's skarn lens, null without one
     */
    public record Column(Dome dome, double r, double top, double base, double cap, List<Vein> veins, Lens lens) {
    }

    /**
     * Creates the shape model.
     *
     * @param params dome settings, used for the vein swarm
     */
    public GreisenShape(GreisenParams params) {
        this.params = params;
    }

    /**
     * Gives the part of a dome at a position.
     *
     * @param dome the dome
     * @param seed world seed
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return the zone, empty outside the dome, its veins and its lens
     */
    public Optional<Zone> zoneAt(Dome dome, long seed, int x, int y, int z) {
        return zoneAt(column(dome, seed, x, z), x, y, z);
    }

    /**
     * Works out what a column of a dome holds.
     *
     * @param dome the dome
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return the column
     */
    public Column column(Dome dome, long seed, int x, int z) {
        double r = Math.hypot(x - dome.x(), z - dome.z());
        double top = top(dome, r);
        List<Vein> crossing = new ArrayList<>();
        if (r < dome.radius()) {
            for (Vein vein : veins.get(seed ^ dome.salt(), key -> swarm(dome, key))) {
                if (crosses(vein, dome, top, x, z)) {
                    crossing.add(vein);
                }
            }
        }
        Lens lens = dome.skarn() ? lenses.get(seed ^ dome.salt(), key -> lens(dome, key)) : null;
        return new Column(dome, r, top, base(dome, seed, x, z), cap(dome, r), crossing, lens);
    }

    /**
     * Gives the part of a dome at a height of a worked-out column.
     *
     * @param column the column
     * @param x world X of the column
     * @param y world Y
     * @param z world Z of the column
     * @return the zone, empty outside the dome, its veins and its lens
     */
    public Optional<Zone> zoneAt(Column column, int x, int y, int z) {
        return partAt(column, x, y, z).map(Part::zone);
    }

    /**
     * Gives the part of a dome at a height of a worked-out column, with the ore shoot factor in its veins.
     *
     * @param column the column
     * @param x world X of the column
     * @param y world Y
     * @param z world Z of the column
     * @return the part, empty outside the dome, its veins and its lens
     */
    public Optional<Part> partAt(Column column, int x, int y, int z) {
        Dome dome = column.dome();
        if (y <= column.top() && y >= column.base()) {
            return Optional.of(new Part(column.top() - y < column.cap() ? Zone.GREISEN : Zone.GRANITE, 1.0));
        }
        if (column.lens() != null) {
            Optional<Zone> lens = inLens(column.lens(), x, y, z);
            if (lens.isPresent()) {
                return Optional.of(new Part(lens.get(), 1.0));
            }
        }
        if (y > column.top()) {
            double height = y - dome.roofY();
            for (Vein vein : column.veins()) {
                if (y - column.top() > vein.height() + VeinBody.FRAY) {
                    continue;
                }
                double distance = Math.abs(across(vein, x, z) - height * vein.slope());
                if (distance > 3.0 * vein.halfWidth()) {
                    continue;
                }
                double along = along(vein, x, z);
                double half = vein.halfWidth() * VeinBody.swell(vein.seed(), along, y)
                        * thinning(vein, column, along, y);
                if (distance <= half) {
                    return Optional.of(new Part(Zone.VEIN, VeinBody.shoot(vein.seed(), along, y)));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Gives how far a vein has thinned out at a point: frayed at its side ends and its top, and toward the dome rim.
     *
     * @param vein the vein
     * @param column the column the point lies in
     * @param along position along strike from the vein centre in blocks
     * @param y world Y
     * @return factor on the half width in [0, 1]; 0 beyond its ends and outside the rim
     */
    static double thinning(Vein vein, Column column, double along, int y) {
        double edge = column.dome().radius() - VeinBody.FRAY
                + VeinBody.FRAY * ValueNoise.sample2(vein.seed() ^ RIM_SALT, along, y, FRAY_WAVELENGTH);
        double rim = Math.max(0.0, Math.min(1.0, (edge - column.r()) / RIM_TAPER));
        return rim * VeinBody.taper(vein.seed(), along, y, vein.halfLength(), Double.NEGATIVE_INFINITY,
                column.top() + vein.height());
    }

    /**
     * Gives the top of the granite at a distance from the axis: a rounded dome on its base.
     *
     * @param dome the dome
     * @param r horizontal distance from the axis
     * @return top Y, negative infinity outside the radius
     */
    static double top(Dome dome, double r) {
        if (r >= dome.radius()) {
            return Double.NEGATIVE_INFINITY;
        }
        double f = r / dome.radius();
        return BASE + (dome.roofY() - BASE) * Math.sqrt(1.0 - f * f);
    }

    /**
     * Gives the thickness of the greisen cap at a distance from the axis, thinning toward its rim.
     *
     * @param dome the dome
     * @param r horizontal distance from the axis
     * @return thickness in blocks, 0 outside the cap
     */
    private static double cap(Dome dome, double r) {
        if (r >= dome.capRadius()) {
            return 0.0;
        }
        double f = r / dome.capRadius();
        return dome.capThickness() * (1.0 - f * f);
    }

    /**
     * Gives the frayed base of the granite.
     *
     * @param dome the dome
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return base Y, within the fray of {@link #BASE}
     */
    private static double base(Dome dome, long seed, int x, int z) {
        return BASE + FRAY * ValueNoise.sample2(seed ^ dome.salt(), x, z, FRAY_WAVELENGTH);
    }

    /**
     * Places the skarn lens of a dome on its flank, below the roof.
     *
     * @param dome the dome
     * @param key seed of the lens
     * @return the lens
     */
    private static Lens lens(Dome dome, long key) {
        SplitMix64 rng = new SplitMix64(SplitMix64.mix(key ^ LENS_SALT));
        double angle = rng.nextDouble() * 2.0 * Math.PI;
        double y = dome.roofY() - (dome.roofY() - BASE) * LENS_HEIGHT_SHARE;
        double f = (y - BASE) / (dome.roofY() - BASE);
        double flank = dome.radius() * Math.sqrt(1.0 - f * f) + LENS_GAP;
        return new Lens(dome.x() + Math.cos(angle) * flank, y, dome.z() + Math.sin(angle) * flank, Math.cos(angle),
                Math.sin(angle));
    }

    /**
     * Gives the lens part at a position: skarn toward the dome, marble on the outer side.
     *
     * @param lens the lens
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return skarn or marble inside the lens, empty outside
     */
    private static Optional<Zone> inLens(Lens lens, int x, int y, int z) {
        double out = (x - lens.x()) * lens.cos() + (z - lens.z()) * lens.sin();
        double along = -(x - lens.x()) * lens.sin() + (z - lens.z()) * lens.cos();
        double u = along / LENS_HALF_ALONG;
        double v = out / LENS_HALF_ACROSS;
        double w = (y - lens.y()) / LENS_HALF_HEIGHT;
        if (u * u + v * v + w * w > 1.0) {
            return Optional.empty();
        }
        return Optional.of(out > 0.0 ? Zone.MARBLE : Zone.SKARN);
    }

    /**
     * Gives the position of a column along a vein's strike.
     *
     * @param vein the vein
     * @param x world X
     * @param z world Z
     * @return signed distance from the vein centre along strike
     */
    private static double along(Vein vein, int x, int z) {
        return (x - vein.x()) * vein.cos() + (z - vein.z()) * vein.sin();
    }

    /**
     * Gives the distance of a column across a vein's strike, at the height of the roof.
     *
     * @param vein the vein
     * @param x world X
     * @param z world Z
     * @return signed distance across strike
     */
    private static double across(Vein vein, int x, int z) {
        return -(x - vein.x()) * vein.sin() + (z - vein.z()) * vein.cos();
    }

    /**
     * Tells whether a vein can pass through a column anywhere between the dome surface and its frayed top.
     *
     * @param vein the vein
     * @param dome the dome
     * @param top top Y of the granite in the column
     * @param x world X
     * @param z world Z
     * @return true if some height of the column lies in the vein
     */
    private static boolean crosses(Vein vein, Dome dome, double top, int x, int z) {
        if (Math.abs(along(vein, x, z)) > vein.halfLength() + VeinBody.FRAY) {
            return false;
        }
        double across = across(vein, x, z);
        double bottom = (top - dome.roofY()) * vein.slope();
        double peak = (top + vein.height() + VeinBody.FRAY - dome.roofY()) * vein.slope();
        double margin = 3.0 * vein.halfWidth();
        return across >= Math.min(bottom, peak) - margin && across <= Math.max(bottom, peak) + margin;
    }

    /**
     * Rolls the vein swarm of a dome: steep veins of roughly one direction over its cap.
     *
     * @param dome the dome
     * @param key seed of the swarm
     * @return the veins
     */
    private List<Vein> swarm(Dome dome, long key) {
        SplitMix64 rng = new SplitMix64(SplitMix64.mix(key ^ VEIN_SALT));
        List<Vein> list = new ArrayList<>();
        double spread = dome.capRadius() * VEIN_SPREAD;
        for (int i = params.veins().pick(rng); i > 0; i--) {
            long seed = SplitMix64.mix(key ^ VEIN_SALT ^ i);
            double strike = dome.strike() + rng.nextDouble(-STRIKE_SPREAD, STRIKE_SPREAD);
            double cos = Math.cos(strike);
            double sin = Math.sin(strike);
            double along = rng.nextDouble(-spread, spread);
            double across = rng.nextDouble(-spread, spread);
            double dip = Math.toRadians(params.veinDip().pick(rng));
            list.add(new Vein(dome.x() + along * cos - across * sin, dome.z() + along * sin + across * cos, cos, sin,
                    params.veinLength().pick(rng) / 2.0, params.veinWidth().pick(rng) / 2.0,
                    params.veinHeight().pick(rng), Math.cos(dip) / Math.sin(dip), seed));
        }
        return List.copyOf(list);
    }
}
