package de.wirezat.realisticores;

import de.wirezat.realisticores.ore.BlockIds;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;

/** Decides whether a configured feature places one of the configured ores. */
public final class OreMatcher {
    private static final Map<Block, Block> VEIN_ORES = Map.of(Blocks.DEEPSLATE_IRON_ORE, Blocks.DEEPSLATE_IRON_ORE,
            Blocks.RAW_IRON_BLOCK, Blocks.DEEPSLATE_IRON_ORE, Blocks.COPPER_ORE, Blocks.COPPER_ORE,
            Blocks.RAW_COPPER_BLOCK, Blocks.COPPER_ORE);

    private final Set<Block> blocks = new HashSet<>();
    private final Set<TagKey<Block>> tags = new HashSet<>();
    private final Set<String> exemptMods;
    private final Map<ResourceLocation, BlockState> featureOres = new HashMap<>();

    /**
     * Builds a matcher from config entries.
     *
     * @param entries block ids, or block tag ids prefixed with {@code #}; unknown blocks are ignored
     * @param exemptMods mod ids whose features and blocks tag entries never suppress
     * @param featureOres ore block of features that are no ore features, as {@code feature=block}; unknown blocks
     *     are ignored
     */
    public OreMatcher(List<? extends String> entries, List<? extends String> exemptMods,
            List<? extends String> featureOres) {
        this.exemptMods = Set.copyOf(exemptMods);
        for (String entry : featureOres) {
            int split = entry.indexOf('=');
            BlockIds.state(entry.substring(split + 1)).ifPresent(
                    state -> this.featureOres.put(ResourceLocation.parse(entry.substring(0, split)), state));
        }
        for (String entry : entries) {
            if (entry.startsWith("#")) {
                tags.add(TagKey.create(Registries.BLOCK, ResourceLocation.parse(entry.substring(1))));
            } else {
                BlockIds.block(entry).ifPresent(blocks::add);
            }
        }
    }

    /**
     * Checks a configured feature against the ore list. Only the overworld is affected, so ores of other
     * dimensions that share a tag with a replaced ore stay. A feature of an exempt mod is only suppressed
     * by block ids listed one by one. A feature of another kind counts as an ore feature of the block the
     * config names for it.
     *
     * @param dimension the dimension the feature is placed in
     * @param feature the feature about to be placed, with its id if it is registered
     * @return true in the overworld if it is an ore feature with at least one target block in the list
     */
    public boolean suppresses(ResourceKey<Level> dimension, Holder<ConfiguredFeature<?, ?>> feature) {
        if (dimension != Level.OVERWORLD) {
            return false;
        }
        if (feature.value().config() instanceof OreConfiguration ore) {
            for (OreConfiguration.TargetBlockState target : ore.targetStates) {
                if (suppressesTarget(feature, target.state)) {
                    return true;
                }
            }
            return false;
        }
        BlockState named = feature.unwrapKey().map(key -> featureOres.get(key.location())).orElse(null);
        return named != null && suppressesTarget(feature, named);
    }

    /**
     * Tells whether a block a feature places makes the feature suppressed.
     *
     * @param feature the feature, with its id if it is registered
     * @param state block the feature places
     * @return true if the block is listed, or has a listed tag and neither feature nor block is exempt
     */
    private boolean suppressesTarget(Holder<ConfiguredFeature<?, ?>> feature, BlockState state) {
        return blocks.contains(state.getBlock()) || matchesTag(state) && feature.unwrapKey()
                .filter(key -> exemptMods.contains(key.location().getNamespace())).isEmpty();
    }

    /**
     * Tells whether a block of a vanilla ore vein belongs to a suppressed ore.
     *
     * @param state block the ore vein would place
     * @return true for the vein ore and its raw block if the vein ore is in the list; false for the filler rock
     */
    public boolean suppressesVein(BlockState state) {
        Block ore = VEIN_ORES.get(state.getBlock());
        return ore != null && matches(ore.defaultBlockState());
    }

    /**
     * Tells whether a block state is in the ore list.
     *
     * @param state target state of an ore feature
     * @return true if the block or one of its tags is listed
     */
    private boolean matches(BlockState state) {
        return blocks.contains(state.getBlock()) || matchesTag(state);
    }

    /**
     * Tells whether a block state has a listed tag and comes from a mod that is not exempt.
     *
     * @param state target state of an ore feature
     * @return true if one of its tags is listed and its mod is not exempt
     */
    private boolean matchesTag(BlockState state) {
        if (exemptMods.contains(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace())) {
            return false;
        }
        for (TagKey<Block> tag : tags) {
            if (state.is(tag)) {
                return true;
            }
        }
        return false;
    }
}
