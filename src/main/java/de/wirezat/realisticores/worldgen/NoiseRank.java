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
    private static final Ranks RANKS;
    private static final Ranks RANKS3;

    static {
        double[] values = new double[SAMPLES];
        double[] values3 = new double[SAMPLES];
        for (int i = 0; i < SAMPLES; i++) {
            values[i] = ValueNoise.sample2(0L, (i * R2_X % 1.0) * SPAN, (i * R2_Z % 1.0) * SPAN);
            values3[i] = ValueNoise.sample3(0L, (i * R3_X % 1.0) * SPAN, (i * R3_Y % 1.0) * SPAN,
                    (i * R3_Z % 1.0) * SPAN);
        }
        Arrays.sort(values);
        Arrays.sort(values3);
        RANKS = new Ranks(values);
        RANKS3 = new Ranks(values3);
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
        return RANKS.of(ValueNoise.sample2(seed, x, z, wavelength));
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
        return RANKS3.of(ValueNoise.sample3(seed, x, y, z, wavelength));
    }

    /** Sorted noise samples with a bucket index over their range, for ranking a value without a full search. */
    static final class Ranks {
        private final double[] sorted;
        private final int[] firstInBucket;
        private final double min;
        private final double scale;

        /**
         * Indexes sorted samples into as many equally wide buckets as there are samples.
         *
         * @param sorted noise samples in ascending order
         */
        Ranks(double[] sorted) {
            this.sorted = sorted;
            this.min = sorted[0];
            this.scale = sorted.length / Math.max(Double.MIN_NORMAL, sorted[sorted.length - 1] - min);
            this.firstInBucket = new int[sorted.length + 1];
            int index = 0;
            for (int bucket = 0; bucket <= sorted.length; bucket++) {
                while (index < sorted.length && bucket(sorted[index]) < bucket) {
                    index++;
                }
                firstInBucket[bucket] = index;
            }
        }

        /**
         * Gives the bucket of a value.
         *
         * @param value the value
         * @return bucket index, 0 below the smallest sample, the sample count at and above the largest
         */
        private int bucket(double value) {
            return (int) Math.max(0.0, Math.min(sorted.length, (value - min) * scale));
        }

        /**
         * Gives the share of samples below a value.
         *
         * @param value the value
         * @return share of samples below the value, in [0, 1]
         */
        double of(double value) {
            int index = firstInBucket[bucket(value)];
            while (index < sorted.length && sorted[index] < value) {
                index++;
            }
            return (double) index / sorted.length;
        }
    }
}
