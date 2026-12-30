package de.wirezat.realisticores.advancement;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.RealisticOres;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Reports game events to the advancements. */
public final class AdvancementEvents {
    private static final ResourceLocation COLLECTION =
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "all");

    private AdvancementEvents() {
    }

    /**
     * Reports a block a player mined with a tool that harvests it.
     *
     * @param event the block break event
     */
    public static void onBreak(BlockEvent.BreakEvent event) {
        if (event.getPlayer() instanceof ServerPlayer player
                && player.hasCorrectToolForDrops(event.getState(), player.level(), event.getPos())) {
            ModTriggers.BLOCK_MINED.get().trigger(player, event.getState());
        }
    }

    /**
     * Credits the deposits that do not occur in this world in the collection advancement.
     *
     * @param event the login event
     */
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            AdvancementHolder all = player.server.getAdvancements().get(COLLECTION);
            if (all != null) {
                OreConfig.Resolved resolved = OreConfig.resolved();
                DepositFinds.missing(id -> DepositFinds.findable(resolved, id))
                        .forEach(id -> player.getAdvancements().award(all, id));
            }
        }
    }
}
