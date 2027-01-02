package de.wirezat.realisticores.smelter;

import de.wirezat.realisticores.machine.MachineBlockEntity;
import de.wirezat.realisticores.machine.MachineMenu;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.ContainerLevelAccess;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.SlotItemHandler;

/** Menu of the smelters: two inputs, fuel, two outputs, the player inventory and the nether star of the forge. */
public class SmelterMenu extends AbstractContainerMenu implements MachineMenu {
    public static final int INPUT_X = 10;
    public static final int MOLTEN_INPUT_X = 30;
    public static final int PRIMARY_Y = 18;
    public static final int SECONDARY_Y = 41;
    public static final int FUEL_Y = 64;
    public static final int MOLTEN_OUTPUT_X = 130;
    public static final int OUTPUT_X = 150;
    public static final int RESULT_Y = 41;
    public static final int BYPRODUCT_Y = 64;
    public static final int SWITCH_X = MOLTEN_OUTPUT_X - 1;
    public static final int SWITCH_Y = PRIMARY_Y - 1;
    public static final int SWITCH_STEP = OUTPUT_X - MOLTEN_OUTPUT_X;
    public static final int MIX = 0;
    public static final int SMELT = 1;
    public static final int STAR_X = 67;
    public static final int STAR_Y = 57;
    private static final int PLAYER_END = SmelterBlockEntity.SLOTS + 36;
    private static final float STAR_VOLUME = 0.3F;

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
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.PRIMARY_SLOT, INPUT_X,
                PRIMARY_Y));
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.SECONDARY_SLOT, INPUT_X,
                SECONDARY_Y));
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.FUEL_SLOT, INPUT_X, FUEL_Y));
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.RESULT_SLOT, OUTPUT_X,
                RESULT_Y));
        addSlot(new SlotItemHandler(smelter.inventory(), SmelterBlockEntity.BYPRODUCT_SLOT, OUTPUT_X,
                BYPRODUCT_Y));
        for (int row = 0; row < 3; row++) {
            for (int column = 0; column < 9; column++) {
                addSlot(new Slot(inventory, column + row * 9 + 9, 8 + column * 18, 95 + row * 18));
            }
        }
        for (int column = 0; column < 9; column++) {
            addSlot(new Slot(inventory, column, 8 + column * 18, 153));
        }
        if (smelter.station().holdsStar()) {
            addSlot(new StarSlot(smelter));
        }
        addDataSlots(data);
    }

    /**
     * Molten metal in one of the liquid places.
     *
     * @param stack liquid and amount, empty without one
     * @param left ticks until it is solid
     * @param total ticks the whole cooling takes, 0 for an input
     */
    public record Molten(FluidStack stack, int left, int total) {
        /**
         * Tells whether the metal is losing its heat right now.
         *
         * @return true between the start and the end of the cooling
         */
        public boolean isCooling() {
            return left > 0 && left < total;
        }

        /**
         * Gives how much of the cooling has passed.
         *
         * @return share from 0 to 1
         */
        public float cooled() {
            return total == 0 ? 0 : 1 - (float) left / total;
        }
    }

    /** The places for molten metal, in the order of the synchronized values. */
    public enum MoltenPlace {
        INPUT(MOLTEN_INPUT_X, PRIMARY_Y), RESULT(MOLTEN_OUTPUT_X, RESULT_Y), BYPRODUCT(MOLTEN_OUTPUT_X, BYPRODUCT_Y);

        static final int VALUES = 4;
        private final int x;
        private final int y;

        /**
         * Creates a place.
         *
         * @param x left edge in the window
         * @param y top edge in the window
         */
        MoltenPlace(int x, int y) {
            this.x = x;
            this.y = y;
        }

        /**
         * Gives the left edge in the window.
         *
         * @return the column
         */
        public int x() {
            return x;
        }

        /**
         * Gives the top edge in the window.
         *
         * @return the row
         */
        public int y() {
            return y;
        }
    }

    /**
     * Gives what is in a place for molten metal.
     *
     * @param place the place
     * @return metal, amount and cooling
     */
    public Molten molten(MoltenPlace place) {
        return molten(data, place);
    }

    /**
     * Reads what is in a place for molten metal.
     *
     * @param data synchronized values of the smelter
     * @param place the place
     * @return metal, amount and cooling
     */
    static Molten molten(ContainerData data, MoltenPlace place) {
        int first = SmelterBlockEntity.CYCLE_VALUES + place.ordinal() * MoltenPlace.VALUES;
        return new Molten(new FluidStack(BuiltInRegistries.FLUID.byId(data.get(first)), data.get(first + 1)),
                data.get(first + 2), data.get(first + 3));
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
     * Tells which side the switch is on.
     *
     * @return true for Smelt, false for Mix
     */
    public boolean smelts() {
        return smelter.smelts();
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (!station().hasSwitch() || button != MIX && button != SMELT) {
            return false;
        }
        smelter.setSmelts(button == SMELT);
        return true;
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
                ? moveItemStackTo(stack, SmelterBlockEntity.SLOTS, PLAYER_END, true)
                : moveItemStackTo(stack, SmelterBlockEntity.FUEL_SLOT, SmelterBlockEntity.FUEL_SLOT + 1, false)
                        || station().holdsStar() && moveItemStackTo(stack, PLAYER_END, PLAYER_END + 1, false)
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

    /** Slot that takes one nether star and never gives it back. */
    public static final class StarSlot extends SlotItemHandler {
        private final SmelterBlockEntity smelter;

        /**
         * Creates the slot.
         *
         * @param smelter the furnace that holds the star
         */
        private StarSlot(SmelterBlockEntity smelter) {
            super(smelter.star(), 0, STAR_X, STAR_Y);
            this.smelter = smelter;
        }

        @Override
        public void setByPlayer(ItemStack added, ItemStack before) {
            super.setByPlayer(added, before);
            Level level = smelter.getLevel();
            if (!level.isClientSide && before.isEmpty() && !added.isEmpty()) {
                level.playSound(null, smelter.getBlockPos(), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS,
                        STAR_VOLUME, 1);
            }
        }
    }
}
