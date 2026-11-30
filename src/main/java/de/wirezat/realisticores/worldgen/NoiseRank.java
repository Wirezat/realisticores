package de.wirezat.realisticores.worldgen;

import java.util.Arrays;

/** Turns value noise into ranks, so a share of 0.1 covers a tenth of the area whatever the noise shape. */
public final class NoiseRank {
    private static final int SAMPLES = 8192;
    private static final double SPAN = 256.0;
    private static final double R2_X = 0.7548776662466927;
    private static final double R2_Z = 0.5698402909980532;
    private static final double R3_X = 0.8191725133961645;
    private static final double R3_Y = 0.6710436067037893;
    private static final double R3_Z = 0.5497004779019703;
    private static final double[] VALUES = new double[SAMPLES];
    private static final double[] VALUES3 = new double[SAMPLES];

    static {
        for (int i = 0; i < SAMPLES; i++) {
            VALUES[i] = ValueNoise.sample2(0L, (i * R2_X % 1.0) * SPAN, (i * R2_Z % 1.0) * SPAN);
            VALUES3[i] = ValueNoise.sample3(0L, (i * R3_X % 1.0) * SPAN, (i * R3_Y % 1.0) * SPAN,
                    (i * R3_Z % 1.0) * SPAN);
        }
        Arrays.sort(VALUES);
        Arrays.sort(VALUES3);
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
    public static double rank(long seed, double x, double z, double wavelength) {
        return rankOf(VALUES, ValueNoise.sample2(seed, x, z, wavelength));
    }

    /**
     * Samples 3D value noise and gives its rank among all 3D noise values.
     *
     * @param seed noise seed
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @param wavelength feature size in blocks
     * @return share of noise values below the sample, in [0, 1]
     */
    public static double rank3(long seed, double x, double y, double z, double wavelength) {
        return rankOf(VALUES3, ValueNoise.sample3(seed, x, y, z, wavelength));
    }

    /**
     * Finds the rank of a value in a sorted sample.
     *
     * @param sorted sorted noise samples
     * @param value the value
     * @return share of samples below the value, in [0, 1]
     */
    private static double rankOf(double[] sorted, double value) {
        int index = Arrays.binarySearch(sorted, value);
        return (double) (index < 0 ? -index - 1 : index) / SAMPLES;
    }
}
