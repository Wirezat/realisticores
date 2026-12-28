package de.wirezat.realisticores.smelter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.junit.jupiter.api.Test;

class SmelterSidesTest {
    private static ItemStackHandler inventory() {
        return new ItemStackHandler(SmelterBlockEntity.SLOTS) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return slot < SmelterBlockEntity.FUEL_SLOT
                        || slot == SmelterBlockEntity.FUEL_SLOT
                                && (stack.is(Items.COAL) || stack.is(Items.LAVA_BUCKET));
            }
        };
    }

    private static void assertFeeds(Direction side, int slot) {
        ItemStackHandler inventory = inventory();
        IItemHandler face = SmelterSides.handlerFor(inventory, side, Direction.NORTH);
        assertEquals(1, face.getSlots());
        assertTrue(face.insertItem(0, new ItemStack(Items.COAL), false).isEmpty());
        assertTrue(inventory.getStackInSlot(slot).is(Items.COAL));
        assertTrue(face.extractItem(0, 1, true).isEmpty());
    }

    @Test
    void facesFeedTheirSlotRelativeToFront() {
        assertFeeds(Direction.UP, SmelterBlockEntity.PRIMARY_SLOT);
        assertFeeds(Direction.EAST, SmelterBlockEntity.SECONDARY_SLOT);
        assertFeeds(Direction.WEST, SmelterBlockEntity.SECONDARY_SLOT);
        assertFeeds(Direction.SOUTH, SmelterBlockEntity.FUEL_SLOT);
        assertNull(SmelterSides.handlerFor(inventory(), Direction.NORTH, Direction.NORTH));
    }

    @Test
    void bottomYieldsOutputsAndSpentFuelContainersButNotFuel() {
        ItemStackHandler inventory = inventory();
        IItemHandler bottom = SmelterSides.handlerFor(inventory, Direction.DOWN, Direction.NORTH);
        inventory.setStackInSlot(SmelterBlockEntity.FUEL_SLOT, new ItemStack(Items.LAVA_BUCKET));
        assertTrue(bottom.extractItem(0, 1, true).isEmpty());
        inventory.setStackInSlot(SmelterBlockEntity.FUEL_SLOT, new ItemStack(Items.BUCKET));
        inventory.setStackInSlot(SmelterBlockEntity.RESULT_SLOT, new ItemStack(Items.GOLD_NUGGET));
        inventory.setStackInSlot(SmelterBlockEntity.BYPRODUCT_SLOT, new ItemStack(Items.CLAY_BALL));
        assertTrue(bottom.extractItem(0, 1, true).is(Items.BUCKET));
        assertTrue(bottom.extractItem(1, 1, true).is(Items.GOLD_NUGGET));
        assertTrue(bottom.extractItem(2, 1, true).is(Items.CLAY_BALL));
        inventory.setStackInSlot(SmelterBlockEntity.FUEL_SLOT, ItemStack.EMPTY);
        assertEquals(1, bottom.insertItem(0, new ItemStack(Items.COAL), false).getCount());
    }
}
