package de.wirezat.realisticores.compat.jeiworldgen.mixin;

import de.wirezat.realisticores.compat.worldgen.SuppressedFeatures;
import java.util.Map;
import java.util.Set;
import net.minecraft.core.HolderSet;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Pseudo
@Mixin(targets = "de.larsensmods.jeiworldgen.util.OreGenDataBuilder", remap = false)
public abstract class OreGenDataBuilderMixin {
    /**
     * Removes the suppressed features before JEIWorldGen turns the feature lists into its pages.
     *
     * @param ores features of the ore step by biome
     * @param decorations features of the decoration step by biome
     * @param modules compat modules of JEIWorldGen
     * @param server the running server
     * @param cir callback, unused
     */
    @Inject(method = "fromRaw", at = @At("HEAD"), require = 0, remap = false)
    private static void realisticores$hideSuppressed(Map<ResourceKey<Biome>, HolderSet<PlacedFeature>> ores,
            Map<ResourceKey<Biome>, HolderSet<PlacedFeature>> decorations, Set<?> modules, MinecraftServer server,
            CallbackInfoReturnable<?> cir) {
        SuppressedFeatures.hide(ores, server);
        SuppressedFeatures.hide(decorations, server);
    }
}
