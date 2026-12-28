package de.wirezat.realisticores.compat.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.OreMatcher;
import java.util.List;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class SuppressedFeaturesTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Holder<PlacedFeature> ore(Block block) {
        OreConfiguration config =
                new OreConfiguration(new BlockMatchTest(Blocks.STONE), block.defaultBlockState(), 9);
        return Holder.direct(
                new PlacedFeature(Holder.direct(new ConfiguredFeature<>(Feature.ORE, config)), List.of()));
    }

    private static ResourceKey<Biome> biome(String id) {
        return ResourceKey.create(Registries.BIOME, ResourceLocation.parse(id));
    }

    @Test
    void hidesOnlySuppressedFeatures() {
        Holder<PlacedFeature> iron = ore(Blocks.IRON_ORE);
        Holder<PlacedFeature> coal = ore(Blocks.COAL_ORE);
        OreMatcher matcher = new OreMatcher(List.of("minecraft:iron_ore"), List.of(), List.of());
        HolderSet<PlacedFeature> visible = SuppressedFeatures.visible(matcher, HolderSet.direct(iron, coal));
        assertEquals(List.of(coal), visible.stream().toList());
    }

    @Test
    void keepsBiomesThatExistOnlyInOtherDimensions() {
        ResourceKey<Biome> glacio = biome("ad_astra:glacio_snowy_barrens");
        ResourceKey<Biome> unused = biome("othermod:unused");
        Set<ResourceKey<Biome>> overworld = Set.of(Biomes.PLAINS);
        assertTrue(SuppressedFeatures.onlyElsewhere(glacio, overworld, Set.of(glacio)));
        assertFalse(SuppressedFeatures.onlyElsewhere(Biomes.PLAINS, overworld, Set.of(Biomes.PLAINS)));
        assertFalse(SuppressedFeatures.onlyElsewhere(unused, overworld, Set.of(glacio)));
    }
}
