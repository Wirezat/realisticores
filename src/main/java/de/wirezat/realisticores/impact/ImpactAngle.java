package de.wirezat.realisticores.impact;

/** Angle at which a meteorite struck, with its share of all craters. */
public enum ImpactAngle {
    STEEP(0.50),
    OBLIQUE(0.43),
    GRAZING(0.07);

    private final double share;

    /**
     * Creates an angle.
     *
     * @param share fraction of all craters struck at this angle
     */
    ImpactAngle(double share) {
        this.share = share;
    }

    /**
     * Picks an angle by the shares.
     *
     * @param roll uniform number in [0, 1)
     * @return the angle whose share band holds the roll
     */
    public static ImpactAngle pick(double roll) {
        double sum = 0.0;
        for (ImpactAngle angle : values()) {
            sum += angle.share;
            if (roll < sum) {
                return angle;
            }
        }
        return GRAZING;
    }
}
