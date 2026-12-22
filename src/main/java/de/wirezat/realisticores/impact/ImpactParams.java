package de.wirezat.realisticores.impact;

import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.worldgen.IntRange;

/**
 * Generation settings of the impact craters.
 *
 * @param small settings of the small craters
 * @param large settings of the large craters
 * @param plume trail of the crater dust, straight in the flight direction
 */
public record ImpactParams(SizeParams small, SizeParams large, PlumeParams plume) {
    /**
     * Settings of one size class.
     *
     * @param cellSize edge of a grid cell in blocks, one crater per cell
     * @param diameter rim diameter in blocks
     */
    public record SizeParams(int cellSize, IntRange diameter) {
    }

    /**
     * Gives the settings of one size class.
     *
     * @param size the size class
     * @return its settings
     */
    public SizeParams of(ImpactSize size) {
        return size == ImpactSize.SMALL ? small : large;
    }

    /**
     * Gives the shipped settings.
     *
     * @return 5 small craters of 15 to 30 and 0.5 large ones of 60 to 90 blocks per 100 square kilometres
     */
    public static ImpactParams defaults() {
        return new ImpactParams(new SizeParams(4472, new IntRange(15, 30)),
                new SizeParams(14142, new IntRange(60, 90)),
                new PlumeParams(16.0, 400.0, 1.0, Double.POSITIVE_INFINITY, 20.0, 0.1, 2.5, 0.6, 0.5, 30.0,
                        PlumeParams.indicatorsOf(ImpactCrater.ID)));
    }
}
