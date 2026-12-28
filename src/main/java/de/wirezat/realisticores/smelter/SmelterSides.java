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
     * Wraps the inventory so a face only reaches its own slots: top feeds the first input, left and right the second,
     * back the fuel; the bottom yields both outputs and fuel slot items that do not burn, such as empty buckets.
     *
     * @param inventory the full smelter inventory
     * @param side the face being accessed, or null for unrestricted access
     * @param facing the horizontal front of the smelter
     * @return the handler to expose on that face, null on the front
     */
    @Nullable
    static IItemHandler handlerFor(ItemStackHandler inventory, @Nullable Direction side, Direction facing) {
        if (side == null) {
            return inventory;
        }
        if (side == facing) {
            return null;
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
        int fed = side == Direction.UP ? SmelterBlockEntity.PRIMARY_SLOT
                : side == facing.getOpposite() ? SmelterBlockEntity.FUEL_SLOT : SmelterBlockEntity.SECONDARY_SLOT;
        return new RangedWrapper(inventory, fed, fed + 1) {
            @Override
            public ItemStack extractItem(int slot, int amount, boolean simulate) {
                return ItemStack.EMPTY;
            }
        };
    }
}
