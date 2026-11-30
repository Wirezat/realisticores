package de.wirezat.realisticores.worldgen;

import java.util.Arrays;

/** Ore in layers: noise stretched along a layer and thin across it, ranked so a wanted share of blocks is ore. */
public final class Bands {
    private static final double BAND_ALONG = 24.0;
    private static final double BAND_ACROSS = 2.0;
    private static final double[] QUANTILES = quantiles();

    private Bands() {
    }

    /**
     * Tells whether a position lies in an ore band.
     *
     * @param seed seed of the body holding the bands
     * @param ore ore id
     * @param share wanted share of ore blocks
     * @param along distance along the layer
     * @param depth depth across the layer
     * @param downDip distance along the layer in the second direction
     * @return true inside a band
     */
    public static boolean inBand(long seed, String ore, double share, double along, double depth, double downDip) {
        double noise = ValueNoise.sample3(seed ^ SplitMix64.mix(ore.hashCode()), along / BAND_ALONG,
                (depth + 0.5) / BAND_ACROSS, downDip / BAND_ALONG);
        int index = (int) ((1.0 - Math.min(1.0, share)) * (QUANTILES.length - 1));
        return noise > QUANTILES[index];
    }

    /**
     * Samples the noise once to find the value below which a given share of it lies.
     *
     * @return sorted noise samples
     */
    private static double[] quantiles() {
        SplitMix64 rng = new SplitMix64(0x42414E44L);
        double[] values = new double[20000];
        for (int i = 0; i < values.length; i++) {
            values[i] = ValueNoise.sample3(1L, rng.nextDouble(-5000, 5000), rng.nextDouble(-5000, 5000),
                    rng.nextDouble(-5000, 5000));
        }
        Arrays.sort(values);
        return values;
    }
}
