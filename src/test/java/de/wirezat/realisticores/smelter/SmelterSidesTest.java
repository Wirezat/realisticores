package de.wirezat.realisticores.smelter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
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

    @Test
    void topFeedsBothInputs() {
        ItemStackHandler inventory = inventory();
        IItemHandler top = SmelterSides.handlerFor(inventory, Direction.UP, Direction.NORTH);
        assertEquals(2, top.getSlots());
        assertTrue(top.insertItem(0, new ItemStack(Items.RAW_GOLD), false).isEmpty());
        assertTrue(top.insertItem(1, new ItemStack(Items.SAND), false).isEmpty());
        assertTrue(inventory.getStackInSlot(SmelterBlockEntity.PRIMARY_SLOT).is(Items.RAW_GOLD));
        assertTrue(inventory.getStackInSlot(SmelterBlockEntity.SECONDARY_SLOT).is(Items.SAND));
        assertTrue(top.extractItem(0, 1, true).isEmpty());
    }

    @Test
    void oneIngredientDoesNotFillBothInputs() {
        IItemHandler top = SmelterSides.handlerFor(inventory(), Direction.UP, Direction.NORTH);
        top.insertItem(0, new ItemStack(Items.IRON_INGOT), false);
        assertEquals(1, top.insertItem(1, new ItemStack(Items.IRON_INGOT), false).getCount());
    }

    @Test
    void leftFeedsFuelAndTheOtherFacesNothing() {
        ItemStackHandler inventory = inventory();
        IItemHandler left = SmelterSides.handlerFor(inventory, Direction.EAST, Direction.NORTH);
        assertEquals(1, left.getSlots());
        assertTrue(left.insertItem(0, new ItemStack(Items.COAL), false).isEmpty());
        assertTrue(inventory.getStackInSlot(SmelterBlockEntity.FUEL_SLOT).is(Items.COAL));
        assertTrue(left.extractItem(0, 1, true).isEmpty());
        for (Direction side : List.of(Direction.NORTH, Direction.SOUTH, Direction.WEST)) {
            assertNull(SmelterSides.handlerFor(inventory, side, Direction.NORTH));
        }
        assertEquals(Direction.WEST, SmelterSides.outlet(Direction.NORTH));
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
