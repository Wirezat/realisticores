package de.wirezat.realisticores;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.logging.LogUtils;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.DynamicOps;
import com.mojang.serialization.JsonOps;
import de.wirezat.realisticores.ore.BlockIds;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import org.slf4j.Logger;

/** Decides whether a configured feature places one of the configured ores. */
public final class OreMatcher {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final DynamicOps<JsonElement> OPS =
            RegistryOps.create(JsonOps.INSTANCE, RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY));
    private static final Map<Block, Block> VEIN_ORES = Map.of(Blocks.DEEPSLATE_IRON_ORE, Blocks.DEEPSLATE_IRON_ORE,
            Blocks.RAW_IRON_BLOCK, Blocks.DEEPSLATE_IRON_ORE, Blocks.COPPER_ORE, Blocks.COPPER_ORE,
            Blocks.RAW_COPPER_BLOCK, Blocks.COPPER_ORE);

    private final Set<Block> blocks = new HashSet<>();
    private final Set<TagKey<Block>> tags = new HashSet<>();
    private final Set<String> exemptMods;
    private final Map<ResourceLocation, BlockState> featureOres = new HashMap<>();
    private final Map<Object, Boolean> otherFeatures = new ConcurrentHashMap<>();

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
     * config names for it, or else of every block its encoded config places.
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
        if (named != null) {
            return suppressesTarget(feature, named);
        }
        Object key = feature.unwrapKey().<Object>map(id -> id).orElse(feature.value());
        return otherFeatures.computeIfAbsent(key, ignored -> suppressesPlacedBlock(feature));
    }

    /**
     * Encodes a feature of another kind and checks every block its config places. Logs once which block
     * suppresses it, or that it cannot be encoded.
     *
     * @param feature the feature, with its id if it is registered
     * @return true if a placed block makes it suppressed; false also if it cannot be encoded
     */
    private boolean suppressesPlacedBlock(Holder<ConfiguredFeature<?, ?>> feature) {
        String id = feature.unwrapKey().map(key -> key.location().toString()).orElse("inline feature");
        DataResult<JsonElement> data;
        try {
            data = ConfiguredFeature.DIRECT_CODEC.encodeStart(OPS, feature.value());
        } catch (RuntimeException e) {
            data = DataResult.error(e::toString);
        }
        if (data.error().isPresent()) {
            LOGGER.warn("Cannot encode feature {} to look for ores: {}", id, data.error().get().message());
            return false;
        }
        List<BlockState> placed = new ArrayList<>();
        placedStates(data.getOrThrow(), placed);
        for (BlockState state : placed) {
            if (suppressesTarget(feature, state)) {
                LOGGER.info("Suppressing feature {} that places {}", id, state);
                return true;
            }
        }
        return false;
    }

    /**
     * Collects the block states an encoded config places, as state objects or block ids, skipping type ids, rule
     * tests, block predicates and structure processors.
     *
     * @param json encoded config or part of it
     * @param out receives every block state found
     */
    private static void placedStates(JsonElement json, List<BlockState> out) {
        if (json.isJsonArray()) {
            json.getAsJsonArray().forEach(element -> placedStates(element, out));
        } else if (json.isJsonObject()) {
            JsonObject object = json.getAsJsonObject();
            if (object.has("predicate_type") || object.has("processor_type") || isBlockPredicate(object)) {
                return;
            }
            if (object.has("Name")) {
                BlockState.CODEC.parse(JsonOps.INSTANCE, object).result().ifPresent(out::add);
                return;
            }
            object.asMap().forEach((key, element) -> {
                if (!key.equals("type") || !element.isJsonPrimitive()) {
                    placedStates(element, out);
                }
            });
        } else if (json.isJsonPrimitive() && json.getAsJsonPrimitive().isString()) {
            ResourceLocation id = ResourceLocation.tryParse(json.getAsString());
            if (id != null) {
                BuiltInRegistries.BLOCK.getOptional(id).ifPresent(block -> out.add(block.defaultBlockState()));
            }
        }
    }

    /**
     * Tells whether an encoded object is a block predicate.
     *
     * @param object encoded part of a config
     * @return true if its type is a registered block predicate type
     */
    private static boolean isBlockPredicate(JsonObject object) {
        ResourceLocation type = object.get("type") instanceof JsonElement element && element.isJsonPrimitive()
                ? ResourceLocation.tryParse(element.getAsString()) : null;
        return type != null && BuiltInRegistries.BLOCK_PREDICATE_TYPE.containsKey(type);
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
