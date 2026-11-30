package de.wirezat.realisticores.greisen;

import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.worldgen.DoubleRange;
import de.wirezat.realisticores.worldgen.IntRange;

/**
 * Where granite domes form and how they are built.
 *
 * @param cellSize grid cell size in blocks; each cell holds at most one group of domes
 * @param chance probability that a cell holds a group
 * @param jitter largest offset of the group from its cell centre, as a fraction of the cell size
 * @param domes fewest and most domes tried per group
 * @param spacing smallest and largest distance between neighbouring domes of a group in blocks
 * @param radius radius of the granite at its base in blocks
 * @param capRadius radius of the greisen cap in blocks
 * @param capThickness thickness of the cap at the axis in blocks
 * @param veins number of veins in the swarm
 * @param veinWidth thickness of a vein in blocks
 * @param veinLength length of a vein in blocks
 * @param veinHeight how far a vein rises above the roof in blocks
 * @param veinDip steepness of the veins in degrees
 * @param skarnChance share of domes with a skarn lens
 * @param minHeight lowest terrain height at a dome's axis
 * @param placementAttempts tries to find a high enough spot for each dome before it is skipped
 * @param plume indicator mineral trail settings
 */
public record GreisenParams(int cellSize, double chance, double jitter, IntRange domes, IntRange spacing,
        IntRange radius, IntRange capRadius, IntRange capThickness, IntRange veins, IntRange veinWidth,
        IntRange veinLength, IntRange veinHeight, DoubleRange veinDip, double skarnChance, int minHeight,
        int placementAttempts, PlumeParams plume) {
    /**
     * Gives the shipped defaults.
     *
     * @return default parameters
     */
    public static GreisenParams defaults() {
        return new GreisenParams(3000, 0.5, 0.3, new IntRange(1, 3), new IntRange(250, 600), new IntRange(60, 100),
                new IntRange(25, 45), new IntRange(8, 16), new IntRange(15, 30), new IntRange(2, 4),
                new IntRange(30, 120), new IntRange(20, 60), new DoubleRange(65.0, 90.0), 0.2, 75, 8,
                new PlumeParams(32.0, 1500.0, 0.6, 0.05, 20.0, 0.08, 2.5, 0.6, 0.5, 30.0,
                        PlumeParams.indicatorsOf(GraniteGreisen.ID)));
    }
}
