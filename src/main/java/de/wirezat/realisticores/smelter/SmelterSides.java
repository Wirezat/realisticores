package de.wirezat.realisticores.smelter;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.items.wrapper.RangedWrapper;
import org.jetbrains.annotations.Nullable;

/** Maps the faces of a smelter to its inventory slots for hoppers and pipes. */
final class SmelterSides {
    private SmelterSides() {
    }

    /**
     * Gives the face that lets molten metal out, on the right as seen from the front.
     *
     * @param facing the horizontal front of the smelter
     * @return the face
     */
    static Direction outlet(Direction facing) {
        return facing.getCounterClockWise();
    }

    /**
     * Wraps the inventory so a face only reaches its own slots: top feeds both inputs, left the fuel; the bottom yields
     * both outputs and fuel slot items that do not burn, such as empty buckets.
     *
     * @param inventory the full smelter inventory
     * @param side the face being accessed, or null for unrestricted access
     * @param facing the horizontal front of the smelter
     * @return the handler to expose on that face, null on the front, the back and the right
     */
    @Nullable
    static IItemHandler handlerFor(ItemStackHandler inventory, @Nullable Direction side, Direction facing) {
        if (side == null) {
            return inventory;
        }
        if (side == Direction.DOWN) {
            return new RangedWrapper(inventory, SmelterBlockEntity.FUEL_SLOT, SmelterBlockEntity.SLOTS) {
                @Override
                public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                    return stack;
                }

                @Override
                public ItemStack extractItem(int slot, int amount, boolean simulate) {
                    return isItemValid(slot, getStackInSlot(slot)) ? ItemStack.EMPTY
                            : super.extractItem(slot, amount, simulate);
                }
            };
        }
        if (side != Direction.UP && side != facing.getClockWise()) {
            return null;
        }
        boolean top = side == Direction.UP;
        return new RangedWrapper(inventory, top ? SmelterBlockEntity.PRIMARY_SLOT : SmelterBlockEntity.FUEL_SLOT,
                top ? SmelterBlockEntity.FUEL_SLOT : SmelterBlockEntity.RESULT_SLOT) {
            @Override
            public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
                boolean inOtherSlot = top && ItemStack.isSameItem(getStackInSlot(1 - slot), stack);
                return inOtherSlot ? stack : super.insertItem(slot, stack, simulate);
            }

            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }
        };
    }
}
