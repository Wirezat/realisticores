package de.wirezat.realisticores.saltpan;

import de.wirezat.realisticores.worldgen.DoubleRange;
import de.wirezat.realisticores.worldgen.IntRange;

/**
 * Generation settings of the salt pans.
 *
 * @param maxRise highest ground above sea level of a pan grid point, in blocks
 * @param reach distance to the four points a grid point is compared with, in blocks
 * @param maxDrop largest height difference to those points, in blocks
 * @param grid spacing of the pan grid in blocks
 * @param share share of the flat dry lowland that lies in pan patches
 * @param wavelength size of the pan patches in blocks
 * @param patchMargin how far above {@code share} the patch noise at a grid point may lie for its cell to be checked
 * @param patchEdge width of the patch rim in units of the patch noise rank
 * @param taper distance from the nearest grid point outside the pan over which the ground rises to its own height
 * @param levelReach radius around a grid point whose lowest pan grid point sets the pan level, in blocks
 * @param rim pan factor above which the crust lies, varying by noise between these bounds
 * @param rimWavelength size of the wiggles of the crust edge in blocks
 * @param coastReach distance within which an ocean or beach makes the crust a coastal sabkha, in blocks
 * @param coastGrid spacing of the biome samples for the coast, in blocks
 * @param gypsum gypsum under the crust in blocks
 * @param patchWavelength size of the lithium and nitratine patches in blocks
 * @param patchShare share of the inland crust inside the patches of one such ore
 */
public record SaltPanParams(int maxRise, int reach, int maxDrop, int grid, double share, double wavelength,
        double patchMargin, double patchEdge, int taper, int levelReach, DoubleRange rim, double rimWavelength,
        int coastReach, int coastGrid, IntRange gypsum, double patchWavelength, double patchShare) {
    /**
     * Gives the start values of the design.
     *
     * @return default settings
     */
    public static SaltPanParams defaults() {
        return new SaltPanParams(5, 16, 2, 16, 0.5, 48.0, 0.2, 0.1, 32, 32, new DoubleRange(0.2, 0.6), 8.0, 48, 16,
                new IntRange(1, 2), 8.0, 0.2);
    }
}
