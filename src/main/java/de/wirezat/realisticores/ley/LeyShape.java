package de.wirezat.realisticores.ley;

import de.wirezat.realisticores.worldgen.SplitMix64;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntBinaryOperator;

/** Geometry of a ley line: the distance to it, its rock zones and its geodes. */
final class LeyShape {
    private static final long GEODE_SALT = 0x47454F4445L;
    private static final long RIFT_SALT = 0x5249465454L;

    private LeyShape() {
    }

    /**
     * A hollow ball of rock in the band.
     *
     * @param x world X of its centre
     * @param y world Y of its centre
     * @param z world Z of its centre
     */
    record Geode(int x, int y, int z) {
    }

    /**
     * The size of the frost rift along one line.
     *
     * @param width width of the open cleft in blocks
     * @param depth depth of the cleft below the ground in blocks
     */
    record Rift(int width, int depth) {
    }

    /**
     * Measures the distance from a point to a line.
     *
     * @param line the line
     * @param x world X
     * @param z world Z
     * @return distance to the nearest point of the line, in blocks
     */
    static double distance(LeyLine line, double x, double z) {
        double dx = line.x1() - line.x0();
        double dz = line.z1() - line.z0();
        double t = Math.clamp(((x - line.x0()) * dx + (z - line.z0()) * dz) / (dx * dx + dz * dz), 0.0, 1.0);
        return Math.hypot(x - line.x0() - t * dx, z - line.z0() - t * dz);
    }

    /**
     * Gives the zone of a position in or near the band.
     *
     * @param lineDistance distance of the column to the nearest line, in blocks
     * @param nodeDistance distance of the column to the nearest node, in blocks
     * @param y world Y
     * @param ground Y of the top solid block of the column
     * @param openSky true if nothing lies on the top solid block
     * @param params ley line settings
     * @return the zone, empty outside the band
     */
    static Optional<Zone> zone(double lineDistance, double nodeDistance, int y, int ground, boolean openSky,
            LeyParams params) {
        if (lineDistance > params.width() / 2.0 || y < params.bottom() || y > ground) {
            return Optional.empty();
        }
        boolean node = nodeDistance <= params.nodeRadius();
        if (node && y == ground && openSky) {
            return Optional.of(Zone.NODE_SURFACE);
        }
        return Optional.of(node && y >= ground - params.shallow() ? Zone.NODE : Zone.BAND);
    }

    /**
     * Lists the geodes of a line near a point, one in the middle of every stretch of geode spacing, deep enough to
     * lie below any rift.
     *
     * @param line the line
     * @param seed world seed
     * @param params ley line settings
     * @param x world X of the point
     * @param z world Z of the point
     * @param reach distance from the point along the line that is searched, in blocks
     * @param terrain height of the original terrain by X and Z
     * @return the geodes
     */
    static List<Geode> geodes(LeyLine line, long seed, LeyParams params, int x, int z, int reach,
            IntBinaryOperator terrain) {
        double dx = line.x1() - line.x0();
        double dz = line.z1() - line.z0();
        double length = Math.hypot(dx, dz);
        double along = ((x - line.x0()) * dx + (z - line.z0()) * dz) / length;
        double spacing = params.geodeSpacing();
        int first = Math.max(0, (int) Math.floor((along - reach) / spacing - 0.5));
        int last = Math.min((int) (length / spacing) - 1, (int) Math.ceil((along + reach) / spacing - 0.5));
        int r = params.geodeRadius();
        List<Geode> out = new ArrayList<>();
        for (int k = first; k <= last; k++) {
            double s = (k + 0.5) * spacing / length;
            int gx = (int) Math.round(line.x0() + s * dx);
            int gz = (int) Math.round(line.z0() + s * dz);
            int low = params.bottom() + r + 1;
            int high = terrain.applyAsInt(gx, gz) - params.riftDepth().max() - r - 1;
            double roll = SplitMix64.unit(hash(seed ^ GEODE_SALT, line, k));
            out.add(new Geode(gx, high <= low ? low : low + (int) (roll * (high - low + 1)), gz));
        }
        return out;
    }

    /**
     * Gives the size of the frost rift along a line.
     *
     * @param line the line
     * @param seed world seed
     * @param params ley line settings
     * @return width and depth, the same for every chunk
     */
    static Rift rift(LeyLine line, long seed, LeyParams params) {
        SplitMix64 rng = new SplitMix64(hash(seed ^ RIFT_SALT, line, 0));
        return new Rift(params.riftWidth().pick(rng), params.riftDepth().pick(rng));
    }

    /**
     * Mixes a seed, a line and a counter into one hash.
     *
     * @param seed salted world seed
     * @param line the line
     * @param k counter along the line
     * @return the hash
     */
    private static long hash(long seed, LeyLine line, int k) {
        long h = seed;
        for (double v : new double[] {line.x0(), line.z0(), line.x1(), line.z1(), k}) {
            h = SplitMix64.mix(h ^ Double.doubleToLongBits(v));
        }
        return h;
    }
}
