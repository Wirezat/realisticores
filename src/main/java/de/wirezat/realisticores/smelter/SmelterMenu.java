package de.wirezat.realisticores.smelter;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Menu of the crucible and the shaft furnace: two inputs, fuel, two outputs and the player inventory. */
public class SmelterMenu extends AbstractContainerMenu {
    private final SmelterBlockEntity smelter;
    private final ContainerData data;

    /**
     * Creates the menu on the client from the packet sent when the smelter is opened.
     *
     * @param id window id
     * @param inventory player inventory
     * @param buffer packet data holding the smelter position
     */
    public SmelterMenu(int id, Inventory inventory, FriendlyByteBuf buffer) {
        this(id, inventory, (SmelterBlockEntity) inventory.player.level().getBlockEntity(buffer.readBlockPos()),
                new SimpleContainerData(SmelterBlockEntity.DATA_VALUES));
    }

    /**
     * Creates the menu on the server.
     *
     * @param id window id
     * @param inventory player inventory
     * @param smelter the smelter block entity
     * @param data synchronized burn and progress values
     */
    public SmelterMenu(int id, Inventory inventory, SmelterBlockEntity smelter, ContainerData data) {
        super(ModSmelter.SMELTER_MENU.get(), id);
        this.smelter = smelter;
        this.data = data;
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.PRIMARY_SLOT, 17, 18));
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.SECONDARY_SLOT, 43, 18));
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.FUEL_SLOT, 43, 54));
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.RESULT_SLOT, 144, 20));
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.BYPRODUCT_SLOT, 144, 54));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 84 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 142));
        }
        addDataSlots(data);
    }

    /**
     * Gives the furnace the menu belongs to.
     *
     * @return the station whose recipes run here
     */
    public Station station() {
        return smelter.station();
    }

    /**
     * Tells whether the smelter is burning.
     *
     * @return true while fuel burns
     */
    public boolean isLit() {
        return data.get(0) > 0;
    }

    /**
     * Tells whether a run is under way.
     *
     * @return true while a recipe can go on and there is progress
     */
    public boolean isSmelting() {
        return data.get(4) > 0 && data.get(2) > 0;
    }

    /**
     * Gives the remaining burn time scaled to the flame sprite.
     *
     * @param height height of the full flame in pixels
     * @return flame height in pixels, at least 1 while fuel burns
     */
    public int litProgress(int height) {
        int duration = data.get(1);
        return duration == 0 ? 0 : Math.ceilDiv(data.get(0) * height, duration);
    }

    /**
     * Gives the progress of the run scaled to a length.
     *
     * @param length length of the full progress
     * @return progress from 0 to the length
     */
    public int progress(int length) {
        int total = data.get(3);
        return total == 0 ? 0 : data.get(2) * length / total;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack original = stack.copy();
        boolean moved = index < SmelterBlockEntity.SLOTS
                ? moveItemStackTo(stack, SmelterBlockEntity.SLOTS, slots.size(), true)
                : moveItemStackTo(stack, SmelterBlockEntity.FUEL_SLOT, SmelterBlockEntity.FUEL_SLOT + 1, false)
                        || moveItemStackTo(stack, 0, SmelterBlockEntity.FUEL_SLOT, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return original;
    }

    @Override
    public boolean stillValid(Player player) {
        return stillValid(ContainerLevelAccess.create(smelter.getLevel(), smelter.getBlockPos()), player,
                smelter.getBlockState().getBlock());
    }
}
