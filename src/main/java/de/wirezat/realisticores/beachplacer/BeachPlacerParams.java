package de.wirezat.realisticores.beachplacer;

import de.wirezat.realisticores.worldgen.IntRange;

/**
 * Settings of the beach placer: where the coast is, which coasts carry heavy mineral sand and how its layers lie.
 *
 * @param coast coast distance rules
 * @param lens province and lens rules
 * @param swash strip at the water line
 * @param beach strip of the upper beach
 * @param dune strip of the dunes behind the beach
 * @param stormShare share of beach columns where the top layer lies open after a storm
 * @param stormWavelength size of the storm patches in blocks
 * @param openRise highest surface above sea level where the swash layer lies open
 * @param gap blocks of light sand between two layers
 * @param draws mineral draws per pan wash
 * @param searchLimit farthest distance in blocks the locate command searches
 */
public record BeachPlacerParams(CoastParams coast, LensParams lens, Strip swash, Strip beach, Strip dune,
        double stormShare, double stormWavelength, int openRise, int gap, int draws, int searchLimit) {

    /**
     * Coast distance rules on the biome grid.
     *
     * @param grid spacing in blocks of the biome samples
     * @param reach largest distance to an ocean biome that still holds layers
     * @param beachReach largest distance to a beach biome of the placer tag, for dunes behind the beach
     */
    public record CoastParams(int grid, int reach, int beachReach) {
    }

    /**
     * Province and lens rules.
     *
     * @param provinceShare share of the coast that is a heavy mineral coast
     * @param provinceWavelength size of the provinces in blocks
     * @param share share of a province coast with a lens
     * @param alongWavelength length of the lenses along the coast in blocks
     * @param acrossWavelength width of the lenses across the coast in blocks
     */
    public record LensParams(double provinceShare, double provinceWavelength, double share, double alongWavelength,
            double acrossWavelength) {
    }

    /**
     * One strip across the coast.
     *
     * @param to largest coast distance of the strip; the strip starts after the one before
     * @param layers fewest and most layers, most in the lens core
     * @param firstDepth depth range of the top layer below the surface
     */
    public record Strip(int to, IntRange layers, IntRange firstDepth) {
    }

    /**
     * Gives the default settings, the values of the design page model.
     *
     * @return the defaults
     */
    public static BeachPlacerParams defaults() {
        return new BeachPlacerParams(new CoastParams(4, 32, 16), new LensParams(0.3, 3000.0, 0.5, 200.0, 24.0),
                new Strip(8, new IntRange(1, 3), new IntRange(1, 1)),
                new Strip(16, new IntRange(1, 2), new IntRange(1, 1)),
                new Strip(32, new IntRange(1, 2), new IntRange(1, 3)), 0.2, 12.0, 1, 1, 16, 6000);
    }
}
