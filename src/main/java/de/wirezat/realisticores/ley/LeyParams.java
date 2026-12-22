package de.wirezat.realisticores.ley;

import de.wirezat.realisticores.worldgen.DoubleRange;
import de.wirezat.realisticores.worldgen.IntRange;

/**
 * Settings of the ley lines.
 *
 * @param lines number of lines each large crater sends out
 * @param length length of one line in blocks
 * @param spread largest random turn of a line from its even share of the circle, in degrees
 */
public record LeyParams(IntRange lines, DoubleRange length, double spread) {
    /**
     * Gives the shipped settings.
     *
     * @return 3 to 5 lines of 6 to 10 km, each turned by up to 20 degrees
     */
    public static LeyParams defaults() {
        return new LeyParams(new IntRange(3, 5), new DoubleRange(6000, 10000), 20.0);
    }
}
