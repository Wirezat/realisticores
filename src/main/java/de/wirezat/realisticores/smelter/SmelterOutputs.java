package de.wirezat.realisticores.smelter;

import net.minecraft.world.item.ItemStack;

/** Checks the output slots of the smelters. */
final class SmelterOutputs {
    private SmelterOutputs() {
    }

    /**
     * Tells whether a stack fits completely into an output slot.
     *
     * @param slot stack in the slot, may be empty
     * @param added stack a run adds, may be empty
     * @return true if nothing of the added stack would be left over
     */
    static boolean fits(ItemStack slot, ItemStack added) {
        return slot.isEmpty() || added.isEmpty() || ItemStack.isSameItemSameComponents(slot, added)
                && slot.getCount() + added.getCount() <= slot.getMaxStackSize();
    }
}
