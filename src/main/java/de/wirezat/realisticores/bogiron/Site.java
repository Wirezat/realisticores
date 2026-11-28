package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.worldgen.Climate;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.neoforged.neoforge.common.Tags;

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
    /**
     * Describes a column of a generated world from its biome.
     *
     * @param groundY Y of the topmost solid block
     * @param seaLevel sea level of the world
     * @param waterDepth number of water source blocks above the ground
     * @param biome biome at the ground
     * @return the column
     */
    public static Site of(int groundY, int seaLevel, int waterDepth, Holder<Biome> biome) {
        return new Site(groundY, seaLevel, waterDepth, Climate.of(biome),
                biome.is(Tags.Biomes.IS_SWAMP) || biome.is(BiomeTags.IS_RIVER), biome.is(BiomeTags.IS_BEACH));
    }
}
