package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.worldgen.Climate;

/**
 * What the field rule needs to know about one block column.
 *
 * @param groundY Y of the topmost solid block
 * @param seaLevel sea level of the world
 * @param waterDepth number of water blocks above the ground, 0 on dry land
 * @param climate climate class of the biome
 * @param wetBiome true in swamps, mangrove swamps and rivers
 * @param shore true on beaches
 */
public record Site(int groundY, int seaLevel, int waterDepth, Climate climate, boolean wetBiome, boolean shore) {
}
