package de.wirezat.realisticores.veins;

import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.worldgen.DoubleRange;
import de.wirezat.realisticores.worldgen.IntRange;

/**
 * Where ore vein districts form and how they are built.
 *
 * @param cellSize grid cell size in blocks; each cell holds at most one group of districts
 * @param chance probability that a cell holds a group
 * @param jitter largest offset of the group from its cell centre, as a fraction of the cell size
 * @param districts fewest and most districts tried per group
 * @param spacing smallest and largest distance between neighbouring districts of a group in blocks
 * @param porphyryDistance distance of a group from a porphyry body in its cell, in blocks
 * @param minHeight lowest terrain height at a district's centre
 * @param placementAttempts tries to find a high enough spot for each district before it is skipped
 * @param radius radius of the andesite cover in blocks
 * @param cover thickness of the andesite cover in blocks
 * @param veins number of veins in a district
 * @param veinLength length of a vein in blocks
 * @param veinWidth mean thickness of a vein in blocks
 * @param veinDip steepness of the veins in degrees
 * @param veinEnd Y of the lower end of a vein
 * @param plume indicator mineral trail settings
 */
public record VeinParams(int cellSize, double chance, double jitter, IntRange districts, IntRange spacing,
        IntRange porphyryDistance, int minHeight, int placementAttempts, IntRange radius, IntRange cover,
        IntRange veins, IntRange veinLength, DoubleRange veinWidth, DoubleRange veinDip, IntRange veinEnd,
        PlumeParams plume) {
    /**
     * Gives the shipped defaults.
     *
     * @return default parameters
     */
    public static VeinParams defaults() {
        return new VeinParams(2000, 0.6, 0.3, new IntRange(1, 2), new IntRange(250, 500), new IntRange(300, 600),
                75, 8, new IntRange(60, 90), new IntRange(30, 60), new IntRange(6, 14), new IntRange(60, 160),
                new DoubleRange(1.0, 3.0), new DoubleRange(70.0, 88.0), new IntRange(-50, -25),
                new PlumeParams(32.0, 1500.0, 0.6, 0.05, 20.0, 0.08, 2.5, 0.6, 0.5, 30.0,
                        PlumeParams.indicatorsOf(OreVeins.ID)));
    }
}
