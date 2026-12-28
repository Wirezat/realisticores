package de.wirezat.realisticores.compat.worldgen;

import com.mojang.logging.LogUtils;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.OreMatcher;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.slf4j.Logger;

/** Removes the features this mod suppresses from the feature lists other mods show to the player. */
public final class SuppressedFeatures {
    private static final Logger LOGGER = LogUtils.getLogger();

    private SuppressedFeatures() {
    }

    /**
     * Removes the suppressed features of every biome that can occur in the overworld.
     *
     * @param features features by biome, changed in place
     * @param server the running server, source of the biomes of each dimension
     */
    public static void hide(Map<ResourceKey<Biome>, HolderSet<PlacedFeature>> features, MinecraftServer server) {
        Set<ResourceKey<Biome>> overworld = new HashSet<>();
        Set<ResourceKey<Biome>> elsewhere = new HashSet<>();
        for (ServerLevel level : server.getAllLevels()) {
            Set<ResourceKey<Biome>> biomes = level.dimension() == Level.OVERWORLD ? overworld : elsewhere;
            level.getChunkSource().getGenerator().getBiomeSource().possibleBiomes()
                    .forEach(biome -> biome.unwrapKey().ifPresent(biomes::add));
        }
        OreMatcher matcher = OreConfig.matcher();
        int hidden = 0;
        for (Map.Entry<ResourceKey<Biome>, HolderSet<PlacedFeature>> entry : features.entrySet()) {
            if (!onlyElsewhere(entry.getKey(), overworld, elsewhere)) {
                HolderSet<PlacedFeature> visible = visible(matcher, entry.getValue());
                hidden += entry.getValue().size() - visible.size();
                entry.setValue(visible);
            }
        }
        LOGGER.info("Hid {} suppressed ore features from the world generation pages", hidden);
    }

    /**
     * Tells whether a biome occurs in other dimensions but not in the overworld.
     *
     * @param biome the biome to check
     * @param overworld biomes of the overworld
     * @param elsewhere biomes of all other dimensions
     * @return true if only other dimensions have the biome; false also if no dimension has it
     */
    static boolean onlyElsewhere(ResourceKey<Biome> biome, Set<ResourceKey<Biome>> overworld,
            Set<ResourceKey<Biome>> elsewhere) {
        return elsewhere.contains(biome) && !overworld.contains(biome);
    }

    /**
     * Keeps the features that still generate in the overworld.
     *
     * @param matcher matcher of the suppressed ores
     * @param features features of one biome
     * @return the features without the suppressed ones, in the same order
     */
    static HolderSet<PlacedFeature> visible(OreMatcher matcher, HolderSet<PlacedFeature> features) {
        return HolderSet.direct(features.stream()
                .filter(feature -> !matcher.suppresses(Level.OVERWORLD, feature.value().feature())).toList());
    }
}
