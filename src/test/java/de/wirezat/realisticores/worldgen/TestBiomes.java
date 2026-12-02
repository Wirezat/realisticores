package de.wirezat.realisticores.worldgen;

import com.mojang.serialization.Lifecycle;
import de.wirezat.realisticores.beachplacer.BeachPlacerCarver;
import de.wirezat.realisticores.evaporite.EvaporiteGenerator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BiFunction;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;

/** Biomes with their savanna, jungle, ocean, river, beach, beach placer and evaporite tags, for tests. */
public final class TestBiomes {
    public static final Registry<Biome> REGISTRY;

    static {
        HolderGetter<Biome> vanilla = VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME);
        MappedRegistry<Biome> biomes = new MappedRegistry<>(Registries.BIOME, Lifecycle.stable());
        List<ResourceKey<Biome>> keys = List.of(Biomes.PLAINS, Biomes.SAVANNA, Biomes.JUNGLE, Biomes.FOREST,
                Biomes.OCEAN, Biomes.RIVER, Biomes.BEACH, Biomes.DESERT, Biomes.BADLANDS, Biomes.WARM_OCEAN);
        keys.forEach(key -> Registry.register(biomes, key, vanilla.getOrThrow(key).value()));
        biomes.freeze();
        biomes.bindTags(Map.of(BiomeTags.IS_SAVANNA, List.of(biomes.getHolderOrThrow(Biomes.SAVANNA)),
                BiomeTags.IS_JUNGLE, List.of(biomes.getHolderOrThrow(Biomes.JUNGLE)),
                BiomeTags.IS_OCEAN, List.of(biomes.getHolderOrThrow(Biomes.OCEAN),
                        biomes.getHolderOrThrow(Biomes.WARM_OCEAN)),
                EvaporiteGenerator.DRY_BIOMES, List.of(biomes.getHolderOrThrow(Biomes.DESERT),
                        biomes.getHolderOrThrow(Biomes.BADLANDS), biomes.getHolderOrThrow(Biomes.WARM_OCEAN)),
                BiomeTags.IS_RIVER, List.of(biomes.getHolderOrThrow(Biomes.RIVER)),
                BiomeTags.IS_BEACH, List.of(biomes.getHolderOrThrow(Biomes.BEACH)),
                BeachPlacerCarver.BIOMES, List.of(biomes.getHolderOrThrow(Biomes.BEACH))));
        REGISTRY = biomes;
    }

    private TestBiomes() {
    }

    /**
     * Gives a biome with its tags.
     *
     * @param key one of plains, savanna, jungle, forest, ocean, river, beach, desert, badlands or warm ocean; warm
     *     ocean stands for a dry sea such as the Dead Sea, in the evaporite tag and an ocean
     * @return the biome holder
     */
    public static Holder<Biome> biome(ResourceKey<Biome> key) {
        return REGISTRY.getHolderOrThrow(key);
    }

    /**
     * Builds a terrain probe from a height and a biome rule.
     *
     * @param seaLevel sea level of the probe
     * @param height terrain height by X and Z
     * @param biome biome by X and Z
     * @return probe that answers from the two rules
     */
    public static TerrainProbe probe(int seaLevel, BiFunction<Integer, Integer, Integer> height,
            BiFunction<Integer, Integer, ResourceKey<Biome>> biome) {
        return new TerrainProbe() {
            @Override
            public int terrainHeight(int x, int z) {
                return height.apply(x, z);
            }

            @Override
            public Climate climate(int x, int z) {
                return Climate.of(TestBiomes.biome(biome.apply(x, z)));
            }

            @Override
            public boolean hasPrecipitation(int x, int y, int z) {
                return TestBiomes.biome(biome.apply(x, z)).value().hasPrecipitation();
            }

            @Override
            public int seaLevel() {
                return seaLevel;
            }

            @Override
            public Optional<Holder<Biome>> biome(int x, int y, int z) {
                return Optional.of(TestBiomes.biome(biome.apply(x, z)));
            }
        };
    }
}
