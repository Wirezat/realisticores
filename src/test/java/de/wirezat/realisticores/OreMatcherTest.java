package de.wirezat.realisticores;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Lifecycle;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class OreMatcherTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.BLOCK.bindTags(Map.of(TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/iron")),
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.IRON_ORE))));
    }

    private static Holder<ConfiguredFeature<?, ?>> oreFeature() {
        OreConfiguration config =
                new OreConfiguration(new BlockMatchTest(Blocks.STONE), Blocks.IRON_ORE.defaultBlockState(), 9);
        return Holder.direct(new ConfiguredFeature<>(Feature.ORE, config));
    }

    private static Holder<ConfiguredFeature<?, ?>> oreFeatureOf(String id) {
        Registry<ConfiguredFeature<?, ?>> registry =
                new MappedRegistry<>(Registries.CONFIGURED_FEATURE, Lifecycle.stable());
        return Registry.registerForHolder(registry, ResourceLocation.parse(id), oreFeature().value());
    }

    private static Holder<ConfiguredFeature<?, ?>> otherFeatureOf(String id) {
        Registry<ConfiguredFeature<?, ?>> registry =
                new MappedRegistry<>(Registries.CONFIGURED_FEATURE, Lifecycle.stable());
        return Registry.registerForHolder(registry, ResourceLocation.parse(id),
                new ConfiguredFeature<>(Feature.NO_OP, NoneFeatureConfiguration.INSTANCE));
    }

    @Test
    void suppressesOtherFeatureWhoseNamedBlockIsSuppressed() {
        List<String> named = List.of("othermod:patch=minecraft:iron_ore");
        Holder<ConfiguredFeature<?, ?>> patch = otherFeatureOf("othermod:patch");
        assertTrue(new OreMatcher(List.of("#c:ores/iron"), List.of(), named).suppresses(Level.OVERWORLD, patch));
        assertFalse(new OreMatcher(List.of("#c:ores/coal"), List.of(), named).suppresses(Level.OVERWORLD, patch));
        assertFalse(new OreMatcher(List.of("#c:ores/iron"), List.of("othermod"), named)
                .suppresses(Level.OVERWORLD, patch));
    }

    @Test
    void suppressesOreFeatureWhoseTargetIsListed() {
        assertTrue(new OreMatcher(List.of("minecraft:iron_ore"), List.of(), List.of())
                .suppresses(Level.OVERWORLD, oreFeature()));
    }

    @Test
    void keepsOreFeatureWhoseTargetIsNotListed() {
        assertFalse(new OreMatcher(List.of("minecraft:coal_ore"), List.of(), List.of())
                .suppresses(Level.OVERWORLD, oreFeature()));
    }

    @Test
    void keepsOreFeatureOfAnotherDimensionEvenIfTargetIsListed() {
        assertFalse(new OreMatcher(List.of("minecraft:iron_ore"), List.of(), List.of())
                .suppresses(Level.NETHER, oreFeature()));
    }

    @Test
    void suppressesVeinOreTogetherWithItsRawBlock() {
        OreMatcher matcher = new OreMatcher(List.of("minecraft:deepslate_iron_ore"), List.of(), List.of());
        assertTrue(matcher.suppressesVein(Blocks.RAW_IRON_BLOCK.defaultBlockState()));
        assertFalse(matcher.suppressesVein(Blocks.RAW_COPPER_BLOCK.defaultBlockState()));
    }

    @Test
    void keepsTaggedOreBlockOfExemptMod() {
        OreMatcher matcher = new OreMatcher(List.of("#c:ores/iron"), List.of("minecraft"), List.of());
        assertFalse(matcher.suppresses(Level.OVERWORLD, oreFeature()));
    }

    @Test
    void keepsTaggedOreFeatureOfExemptMod() {
        OreMatcher matcher = new OreMatcher(List.of("#c:ores/iron"), List.of("othermod"), List.of());
        assertFalse(matcher.suppresses(Level.OVERWORLD, oreFeatureOf("othermod:iron_ore")));
        assertTrue(matcher.suppresses(Level.OVERWORLD, oreFeatureOf("thirdmod:iron_ore")));
    }

    @Test
    void listedBlockIdBeatsExemptMod() {
        OreMatcher matcher = new OreMatcher(List.of("minecraft:iron_ore"), List.of("minecraft", "othermod"), List.of());
        assertTrue(matcher.suppresses(Level.OVERWORLD, oreFeatureOf("othermod:iron_ore")));
    }
}
