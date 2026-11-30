package de.wirezat.realisticores.placer;

import de.wirezat.realisticores.indicator.Plume;
import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.indicator.PlumePath;

/**
 * An indicator trail that can carry placers, with the box outside of which its grains are negligible.
 *
 * @param deposit deposit id of the trail's source
 * @param path the trail
 * @param params trail settings of the deposit kind
 * @param minX west edge of the box in blocks
 * @param minZ north edge of the box in blocks
 * @param maxX east edge of the box in blocks
 * @param maxZ south edge of the box in blocks
 */
public record PlacerTrail(String deposit, PlumePath<?> path, PlumeParams params, int minX, int minZ, int maxX,
        int maxZ) {
    private static final double WIDTHS = 3.0;

    /**
     * Wraps a trail with its box: the path widened by three trail widths at its end and the deposit's outcrop.
     *
     * @param deposit deposit id
     * @param path the trail
     * @param params trail settings
     * @return the trail with its box
     */
    public static PlacerTrail of(String deposit, PlumePath<?> path, PlumeParams params) {
        double length = path.lengths()[path.lengths().length - 1];
        double margin = WIDTHS * (params.startWidth() + params.widthGrowth() * length) + path.source().outcrop();
        double minX = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (int i = 0; i < path.xs().length; i++) {
            minX = Math.min(minX, path.xs()[i]);
            minZ = Math.min(minZ, path.zs()[i]);
            maxX = Math.max(maxX, path.xs()[i]);
            maxZ = Math.max(maxZ, path.zs()[i]);
        }
        return new PlacerTrail(deposit, path, params, (int) Math.floor(minX - margin),
                (int) Math.floor(minZ - margin), (int) Math.ceil(maxX + margin), (int) Math.ceil(maxZ + margin));
    }

    /**
     * Tells whether the box overlaps a rectangle.
     *
     * @param x0 west edge in blocks
     * @param z0 north edge in blocks
     * @param x1 east edge in blocks
     * @param z1 south edge in blocks
     * @return true if box and rectangle share at least one block
     */
    public boolean overlaps(int x0, int z0, int x1, int z1) {
        return x0 <= maxX && x1 >= minX && z0 <= maxZ && z1 >= minZ;
    }

    /**
     * Gives how dense a mineral is at a position, relative to its density at the deposit.
     *
     * @param indicator indicator id
     * @param x world X in blocks
     * @param z world Z in blocks
     * @return density times the source's placer factor, 0 to 1 at factor 1; 0 if the mineral is not shed
     */
    public double density(String indicator, int x, int z) {
        if (!path.source().sheds(indicator)) {
            return 0.0;
        }
        for (PlumeParams.IndicatorParams spread : params.indicators()) {
            if (spread.id().equals(indicator)) {
                double relative = spread.peak() > 0.0 ? Plume.density(path, x, z, params, spread) / spread.peak() : 0.0;
                return relative * path.source().placerFactor(indicator);
            }
        }
        return 0.0;
    }

    /**
     * Gives the direction the trail flows at its segment nearest to a position.
     *
     * @param x world X in blocks
     * @param z world Z in blocks
     * @return unit vector {dx, dz} downstream; {0, 0} for a trail of a single point
     */
    public double[] downstream(double x, double z) {
        double[] xs = path.xs();
        double[] zs = path.zs();
        double best = Double.MAX_VALUE;
        double[] direction = {0.0, 0.0};
        for (int i = 0; i + 1 < xs.length; i++) {
            double dx = xs[i + 1] - xs[i];
            double dz = zs[i + 1] - zs[i];
            double length2 = dx * dx + dz * dz;
            if (length2 == 0.0) {
                continue;
            }
            double t = Math.clamp(((x - xs[i]) * dx + (z - zs[i]) * dz) / length2, 0.0, 1.0);
            double ex = xs[i] + t * dx - x;
            double ez = zs[i] + t * dz - z;
            double distance2 = ex * ex + ez * ez;
            if (distance2 < best) {
                best = distance2;
                double length = Math.sqrt(length2);
                direction = new double[] {dx / length, dz / length};
            }
        }
        return direction;
    }
}
