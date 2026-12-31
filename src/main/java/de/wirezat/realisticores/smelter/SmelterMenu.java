package de.wirezat.realisticores.smelter;

import de.wirezat.realisticores.machine.MachineBlockEntity;
import de.wirezat.realisticores.machine.MachineMenu;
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
public class SmelterMenu extends AbstractContainerMenu implements MachineMenu {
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
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.PRIMARY_SLOT, 10, 20));
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.SECONDARY_SLOT, 36, 20));
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.FUEL_SLOT, 36, 58));
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.RESULT_SLOT, 150, 32));
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.BYPRODUCT_SLOT, 150, 58));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 95 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 153));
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

    @Override
    public MachineBlockEntity machine() {
        return smelter;
    }

    @Override
    public ContainerData data() {
        return data;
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
