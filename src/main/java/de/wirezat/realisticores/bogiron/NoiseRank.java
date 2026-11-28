package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.worldgen.ValueNoise;
import java.util.Arrays;

/** Turns value noise into ranks, so a share of 0.1 covers a tenth of the area whatever the noise shape. */
final class NoiseRank {
    private static final int SAMPLES = 8192;
    private static final double SPAN = 256.0;
    private static final double R2_X = 0.7548776662466927;
    private static final double R2_Z = 0.5698402909980532;
    private static final double[] VALUES = new double[SAMPLES];

    static {
        for (int i = 0; i < SAMPLES; i++) {
            VALUES[i] = ValueNoise.sample2(0L, (i * R2_X % 1.0) * SPAN, (i * R2_Z % 1.0) * SPAN);
        }
        Arrays.sort(VALUES);
    }

    private NoiseRank() {
    }

    /**
     * Samples value noise and gives its rank among all noise values.
     *
     * @param seed noise seed
     * @param x world X
     * @param z world Z
     * @param wavelength feature size in blocks
     * @return share of noise values below the sample, in [0, 1]
     */
    static double rank(long seed, double x, double z, double wavelength) {
        int index = Arrays.binarySearch(VALUES, ValueNoise.sample2(seed, x, z, wavelength));
        return (double) (index < 0 ? -index - 1 : index) / SAMPLES;
    }
}
