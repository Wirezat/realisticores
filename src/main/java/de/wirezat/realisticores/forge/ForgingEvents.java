package de.wirezat.realisticores.forge;

import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.advancement.ModTriggers;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AnvilUpdateEvent;
import net.neoforged.neoforge.event.entity.player.AnvilRepairEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/** Forging on every anvil: offers the forged stack and wears the anvil less than a repair. */
public final class ForgingEvents {
    private static final float BREAK_CHANCE_PER_ITEM = 0.02F;

    private ForgingEvents() {
    }

    /**
     * Registers the forging data and the anvil listeners.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterDataMapTypesEvent event) -> event.register(Forging.DATA));
        NeoForge.EVENT_BUS.addListener(ForgingEvents::onUpdate);
        NeoForge.EVENT_BUS.addListener(ForgingEvents::onTake);
    }

    /**
     * Offers the forged stack for a forgeable item without a second input.
     *
     * @param event the anvil update event
     */
    private static void onUpdate(AnvilUpdateEvent event) {
        ItemStack forged = Forging.resultFor(event.getLeft(), event.getRight());
        if (!forged.isEmpty()) {
            event.setOutput(forged);
            event.setCost(0);
        }
    }

    /**
     * Sets the wear of forging and drops the forged items that no longer fit into the inventory.
     *
     * @param event the event fired when the result is taken, before the inputs are consumed
     */
    private static void onTake(AnvilRepairEvent event) {
        if (Forging.resultFor(event.getLeft(), event.getRight()).isEmpty()) {
            return;
        }
        event.setBreakChance(Forging.breakChance(BREAK_CHANCE_PER_ITEM, event.getLeft().getCount()));
        Player player = event.getEntity();
        if (!player.level().isClientSide && player.containerMenu instanceof AnvilMenu menu) {
            player.drop(menu.getSlot(menu.getResultSlot()).getItem().copy(), false);
        }
        if (player instanceof ServerPlayer smith && event.getLeft().is(ModItems.IRON_BLOOM.get())) {
            ModTriggers.FORGED_IRON.get().trigger(smith);
        }
    }
}
