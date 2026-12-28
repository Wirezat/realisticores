package de.wirezat.realisticores;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Lifecycle;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderSet;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.TagKey;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.MultifaceBlock;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FossilFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.DiskConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.MultifaceGrowthConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.ProbabilityFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.ReplaceBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.level.levelgen.feature.stateproviders.RuleBasedBlockStateProvider;
import net.minecraft.world.level.levelgen.placement.BlockPredicateFilter;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import net.minecraft.world.level.levelgen.structure.templatesystem.AlwaysTrueTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockStateMatchTest;
import net.minecraft.world.level.levelgen.structure.templatesystem.ProcessorRule;
import net.minecraft.world.level.levelgen.structure.templatesystem.RuleProcessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureProcessorList;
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

    @Test
    void suppressesFeatureOfAnotherKindThatPlacesListedBlock() {
        ReplaceBlockConfiguration config = new ReplaceBlockConfiguration(List.of(
                OreConfiguration.target(new BlockMatchTest(Blocks.STONE), Blocks.IRON_ORE.defaultBlockState())));
        Holder<ConfiguredFeature<?, ?>> feature =
                Holder.direct(new ConfiguredFeature<>(Feature.REPLACE_SINGLE_BLOCK, config));
        assertTrue(new OreMatcher(List.of("#c:ores/iron"), List.of(), List.of())
                .suppresses(Level.OVERWORLD, feature));
    }

    @Test
    void keepsFeatureThatOnlyReplacesListedBlock() {
        ReplaceBlockConfiguration config = new ReplaceBlockConfiguration(List.of(OreConfiguration.target(
                new BlockStateMatchTest(Blocks.IRON_ORE.defaultBlockState()), Blocks.STONE.defaultBlockState())));
        Holder<ConfiguredFeature<?, ?>> feature =
                Holder.direct(new ConfiguredFeature<>(Feature.REPLACE_SINGLE_BLOCK, config));
        assertFalse(new OreMatcher(List.of("#c:ores/iron"), List.of(), List.of())
                .suppresses(Level.OVERWORLD, feature));
    }

    @Test
    void keepsFeatureWhoseListedBlockIsOnlyInAProcessor() {
        Holder<StructureProcessorList> processors = Holder.direct(new StructureProcessorList(List.of(
                new RuleProcessor(List.of(new ProcessorRule(new BlockMatchTest(Blocks.STONE), AlwaysTrueTest.INSTANCE,
                        Blocks.IRON_ORE.defaultBlockState()))))));
        List<ResourceLocation> structures = List.of(ResourceLocation.parse("minecraft:fossil/spine_1"));
        FossilFeatureConfiguration config =
                new FossilFeatureConfiguration(structures, structures, processors, processors, 4);
        Holder<ConfiguredFeature<?, ?>> feature = Holder.direct(new ConfiguredFeature<>(Feature.FOSSIL, config));
        assertFalse(new OreMatcher(List.of("#c:ores/iron"), List.of(), List.of())
                .suppresses(Level.OVERWORLD, feature));
    }

    @Test
    void suppressesFeatureWithBlockTargetsThatPlacesListedBlock() {
        DiskConfiguration config = new DiskConfiguration(RuleBasedBlockStateProvider.simple(Blocks.IRON_ORE),
                BlockPredicate.matchesBlocks(Blocks.STONE), ConstantInt.of(2), 1);
        Holder<ConfiguredFeature<?, ?>> feature = Holder.direct(new ConfiguredFeature<>(Feature.DISK, config));
        assertTrue(new OreMatcher(List.of("#c:ores/iron"), List.of(), List.of())
                .suppresses(Level.OVERWORLD, feature));
    }

    @Test
    void keepsFeatureThatOnlyChecksListedBlock() {
        ConfiguredFeature<?, ?> stone = new ConfiguredFeature<>(Feature.SIMPLE_BLOCK,
                new SimpleBlockConfiguration(BlockStateProvider.simple(Blocks.STONE)));
        PlacedFeature placed = new PlacedFeature(Holder.direct(stone), List.of(BlockPredicateFilter.forPredicate(
                BlockPredicate.wouldSurvive(Blocks.IRON_ORE.defaultBlockState(), BlockPos.ZERO))));
        Holder<ConfiguredFeature<?, ?>> feature = Holder.direct(new ConfiguredFeature<>(Feature.RANDOM_PATCH,
                new RandomPatchConfiguration(8, 2, 2, Holder.direct(placed))));
        assertFalse(new OreMatcher(List.of("#c:ores/iron"), List.of(), List.of())
                .suppresses(Level.OVERWORLD, feature));
    }

    @Test
    void suppressesFeatureThatNamesListedBlockById() {
        MultifaceGrowthConfiguration config = new MultifaceGrowthConfiguration((MultifaceBlock) Blocks.GLOW_LICHEN,
                20, true, true, true, 0.5F, HolderSet.direct(Blocks.STONE.builtInRegistryHolder()));
        Holder<ConfiguredFeature<?, ?>> feature =
                Holder.direct(new ConfiguredFeature<>(Feature.MULTIFACE_GROWTH, config));
        assertTrue(new OreMatcher(List.of("minecraft:glow_lichen"), List.of(), List.of())
                .suppresses(Level.OVERWORLD, feature));
    }

    @Test
    void keepsFeatureWhoseTypeIdIsListedBlock() {
        Holder<ConfiguredFeature<?, ?>> feature =
                Holder.direct(new ConfiguredFeature<>(Feature.BAMBOO, new ProbabilityFeatureConfiguration(0.2F)));
        assertFalse(new OreMatcher(List.of("minecraft:bamboo"), List.of(), List.of())
                .suppresses(Level.OVERWORLD, feature));
    }
}
