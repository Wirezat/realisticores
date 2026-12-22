package de.wirezat.realisticores.ley;

import de.wirezat.realisticores.worldgen.DoubleRange;
import de.wirezat.realisticores.worldgen.IntRange;

/**
 * Settings of the ley lines.
 *
 * @param lines number of lines each large crater sends out
 * @param length length of one line in blocks
 * @param spread largest random turn of a line from its even share of the circle, in degrees
 * @param width width of the rock band in blocks
 * @param bottom lowest Y of the band
 * @param nodeRadius distance from a node within which runite and lunar ore grow, in blocks
 * @param runicRadius distance from a node within which runic stone is three times as common, in blocks
 * @param shallow how far below the ground runite grows, in blocks
 * @param geodeSpacing length of line per arcane crystal geode, in blocks
 * @param geodeRadius outer radius of a geode in blocks
 * @param circleRadius distance of the standing stones from their node, in blocks
 * @param circleStones number of standing stones around a node
 * @param stoneHeight height of one standing stone in blocks
 * @param riftDepth depth of a frost rift below the ground, in blocks
 * @param riftWidth width of a frost rift in blocks
 */
public record LeyParams(IntRange lines, DoubleRange length, double spread, double width, int bottom,
        double nodeRadius, double runicRadius, int shallow, double geodeSpacing, int geodeRadius,
        DoubleRange circleRadius, IntRange circleStones, IntRange stoneHeight, IntRange riftDepth,
        IntRange riftWidth) {
    /**
     * Gives the shipped settings.
     *
     * @return 3 to 5 lines of 6 to 10 km, each turned by up to 20 degrees, with the band, node, circle and rift
     *     sizes of the plan
     */
    public static LeyParams defaults() {
        return new LeyParams(new IntRange(3, 5), new DoubleRange(6000, 10000), 20.0, 5.0, -32, 24.0, 32.0, 8,
                200.0, 2, new DoubleRange(8, 14), new IntRange(8, 13), new IntRange(2, 5), new IntRange(10, 25),
                new IntRange(2, 4));
    }
}
