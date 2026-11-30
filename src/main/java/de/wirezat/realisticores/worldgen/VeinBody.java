package de.wirezat.realisticores.worldgen;

/** Shape of a steep ore vein: it swells and pinches, thins out at frayed ends and carries ore in steep shoots. */
public final class VeinBody {
    public static final double FRAY = 5.0;
    public static final double SHOOT_SHARE = 0.3;
    private static final double SHOOT_RICH = 4.0;
    private static final double SHOOT_LEAN = 0.15;
    private static final double NORM = SHOOT_SHARE * SHOOT_RICH + (1.0 - SHOOT_SHARE) * SHOOT_LEAN;
    public static final double RICH = SHOOT_RICH / NORM;
    public static final double LEAN = SHOOT_LEAN / NORM;

    private static final double SWELL_WAVELENGTH = 14.0;
    private static final double SWELL_STRETCH = 1.5;
    private static final double BOTTOM_TAPER = 25.0;
    private static final double END_TAPER = 15.0;
    private static final double TOP_TAPER = 10.0;
    private static final double FRAY_WAVELENGTH = 9.0;
    private static final double SHOOT_ALONG = 10.0;
    private static final double SHOOT_DOWN = 40.0;
    private static final long BOTTOM_SALT = 0x424F54L;
    private static final long END_SALT = 0x454E44L;
    private static final long TOP_SALT = 0x544F50L;
    private static final long SHOOT_SALT = 0x53484FL;

    private VeinBody() {
    }

    /**
     * Gives how much a vein is swollen or pinched at a point of its plane.
     *
     * @param seed seed of the vein
     * @param along position along strike in blocks
     * @param y world Y
     * @return factor on the mean half width, from 0 to 3 with mean 1
     */
    public static double swell(long seed, double along, double y) {
        double rank = NoiseRank.rank(seed, along, y * SWELL_STRETCH, SWELL_WAVELENGTH);
        return 3.0 * rank * rank;
    }

    /**
     * Gives how far a vein has thinned out toward its frayed lower, side and upper ends.
     *
     * @param seed seed of the vein
     * @param along position along strike from the vein centre in blocks
     * @param y world Y
     * @param halfLength half the length of the vein in blocks
     * @param bottomY Y of the lower end
     * @param topY Y of the upper end of a blind vein, positive infinity for a vein that reaches the terrain
     * @return factor on the half width in [0, 1]; 0 beyond the ends
     */
    public static double taper(long seed, double along, double y, double halfLength, double bottomY, double topY) {
        double bottom = bottomY + FRAY * ValueNoise.sample2(seed ^ BOTTOM_SALT, along, 0.0, FRAY_WAVELENGTH);
        double end = halfLength + FRAY * ValueNoise.sample2(seed ^ END_SALT, y, 0.0, FRAY_WAVELENGTH);
        double factor = clamp((y - bottom) / BOTTOM_TAPER) * clamp((end - Math.abs(along)) / END_TAPER);
        if (Double.isFinite(topY)) {
            double top = topY + FRAY * ValueNoise.sample2(seed ^ TOP_SALT, along, 0.0, FRAY_WAVELENGTH);
            factor *= clamp((top - y) / TOP_TAPER);
        }
        return factor;
    }

    /**
     * Gives the ore shoot factor at a point of a vein plane: steep rich streaks on 30 % of the plane.
     *
     * @param seed seed of the vein
     * @param along position along strike in blocks
     * @param y world Y
     * @return {@link #RICH} inside a shoot, {@link #LEAN} outside; the plane averages 1
     */
    public static double shoot(long seed, double along, double y) {
        double rank = NoiseRank.rank(seed ^ SHOOT_SALT, along, y * SHOOT_ALONG / SHOOT_DOWN, SHOOT_ALONG);
        return rank >= 1.0 - SHOOT_SHARE ? RICH : LEAN;
    }

    /**
     * Limits a value to [0, 1].
     *
     * @param value the value
     * @return the clamped value
     */
    private static double clamp(double value) {
        return Math.max(0.0, Math.min(1.0, value));
    }
}
