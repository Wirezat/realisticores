package de.wirezat.realisticores.worldgen;


/** Decides which world positions lie on a craton, using low-frequency value noise. */
public final class CratonMask {
    private static final long SALT = 0x4352415F4B494D42L;

    private final double wavelength;
    private final double threshold;

    /**
     * Creates a craton mask.
     *
     * @param wavelength size of craton regions in blocks
     * @param threshold noise value above which a position is craton
     */
    public CratonMask(double wavelength, double threshold) {
        this.wavelength = wavelength;
        this.threshold = threshold;
    }

    /**
     * Checks whether a position lies on a craton.
     *
     * @param seed world seed
     * @param x world X in blocks
     * @param z world Z in blocks
     * @return true if the noise value at the position exceeds the threshold
     */
    public boolean contains(long seed, double x, double z) {
        return ValueNoise.sample2(seed ^ SALT, x, z, wavelength) > threshold;
    }
}
