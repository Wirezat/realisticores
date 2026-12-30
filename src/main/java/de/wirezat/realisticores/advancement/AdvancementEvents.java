package de.wirezat.realisticores.advancement;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.event.level.BlockEvent;

/** Reports game events to the advancement triggers. */
public final class AdvancementEvents {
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
}
