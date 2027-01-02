package de.wirezat.realisticores.casting;

import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.smelter.SmelterBlock;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidUtil;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.items.IItemHandler;
import org.jetbrains.annotations.Nullable;

/** Block entity of a tundish: its metal, the sides it takes and gives it on, and what clients see running. */
public class TundishBlockEntity extends BlockEntity {
    private static final int SPEED = 10;
    private static final int AFTERGLOW = 20;
    private static final int POUR_AFTERGLOW = 5;
    private static final int LEVEL_STEP = 50;
    private static final String PASSING = "Passing";
    private static final String POURING = "Pouring";

    private final Basin basin = new Basin();
    private final IFluidHandler tank = new Tank();
    private final IFluidHandler inlet = new Tank() {
        @Override
        public int fill(FluidStack resource, FluidAction action) {
            return isFluidValid(0, resource) ? pour(resource, action.simulate()) : 0;
        }
    };
    private final IItemHandler chute = new Chute();
    private FluidStack passing = FluidStack.EMPTY;
    private int passingTicks;
    private int pouringTicks;
    private int shown;

    /**
     * Creates the block entity.
     *
     * @param pos position of the tundish
     * @param state block state of the tundish
     */
    public TundishBlockEntity(BlockPos pos, BlockState state) {
        super(ModCasting.TUNDISH_BLOCK_ENTITY.get(), pos, state);
    }

    /** Lets pipes fill in the same metal and drain what is not clogged. */
    private class Tank implements IFluidHandler {
        @Override
        public int getTanks() {
            return 1;
        }

        @Override
        public FluidStack getFluidInTank(int tank) {
            return basin.isClogged() ? FluidStack.EMPTY : basin.metal();
        }

        @Override
        public int getTankCapacity(int tank) {
            return Basin.CAPACITY;
        }

        @Override
        public boolean isFluidValid(int tank, FluidStack stack) {
            return MoltenMetals.of(stack.getFluid()).isPresent();
        }

        @Override
        public int fill(FluidStack resource, FluidAction action) {
            int filled = isFluidValid(0, resource) ? basin.fill(resource, action.simulate()) : 0;
            if (filled > 0 && action.execute()) {
                setChanged();
            }
            return filled;
        }

        @Override
        public FluidStack drain(FluidStack resource, FluidAction action) {
            return FluidStack.isSameFluidSameComponents(basin.metal(), resource)
                    ? drain(resource.getAmount(), action) : FluidStack.EMPTY;
        }

        @Override
        public FluidStack drain(int maxDrain, FluidAction action) {
            FluidStack drained = basin.drain(maxDrain, action.simulate());
            if (!drained.isEmpty() && action.execute()) {
                setChanged();
            }
            return drained;
        }
    }

    /** Hands items through to whatever takes them below. */
    private class Chute implements IItemHandler {
        /**
         * Finds what stands below.
         *
         * @return its item handler, null if it takes no items
         */
        @Nullable
        private IItemHandler below() {
            return level.getCapability(Capabilities.ItemHandler.BLOCK, worldPosition.below(), Direction.UP);
        }

        @Override
        public int getSlots() {
            IItemHandler below = below();
            return below == null ? 0 : below.getSlots();
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            IItemHandler below = below();
            return below == null ? ItemStack.EMPTY : below.getStackInSlot(slot);
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            IItemHandler below = below();
            return below == null ? stack : below.insertItem(slot, stack, simulate);
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            return ItemStack.EMPTY;
        }

        @Override
        public int getSlotLimit(int slot) {
            IItemHandler below = below();
            return below == null ? 0 : below.getSlotLimit(slot);
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            IItemHandler below = below();
            return below != null && below.isItemValid(slot, stack);
        }
    }

    /**
     * Gives the content.
     *
     * @return the basin
     */
    public Basin basin() {
        return basin;
    }

    /**
     * Gives the metal that came in on the left a moment ago.
     *
     * @return the metal, empty if nothing runs
     */
    public FluidStack passing() {
        return passing;
    }

    /**
     * Tells whether metal runs out below.
     *
     * @return true while it runs
     */
    public boolean isPouring() {
        return pouringTicks > 0;
    }

    /**
     * Gives the liquids a side lets in or out.
     *
     * @param side the side, or null for none in particular
     * @return the whole row on the left beside a furnace, only this basin elsewhere
     */
    IFluidHandler fluidHandler(@Nullable Direction side) {
        Direction facing = getBlockState().getValue(TundishBlock.FACING);
        return side == TundishBlock.left(facing) && isFurnace(level.getBlockState(worldPosition.relative(side)), facing)
                ? inlet : tank;
    }

    /**
     * Gives the way for items from above.
     *
     * @param side the side, or null for none in particular
     * @return what takes items below, null on any side but the top
     */
    @Nullable
    IItemHandler itemHandler(@Nullable Direction side) {
        return side == Direction.UP ? chute : null;
    }

    /**
     * Tells whether a block is a furnace that gives its metal into this row.
     *
     * @param state the block on the left
     * @param facing the front of the tundish
     * @return true for a furnace that looks the same way
     */
    private static boolean isFurnace(BlockState state, Direction facing) {
        return state.getBlock() instanceof SmelterBlock && state.getValue(SmelterBlock.FACING) == facing;
    }

    /**
     * Finds the next tundish of the row.
     *
     * @param toTheLeft true for the one before this
     * @return the tundish, null at the end of the row
     */
    @Nullable
    private TundishBlockEntity neighbor(boolean toTheLeft) {
        Direction facing = getBlockState().getValue(TundishBlock.FACING);
        Direction left = TundishBlock.left(facing);
        return level.getBlockEntity(worldPosition.relative(toTheLeft ? left : left.getOpposite()))
                instanceof TundishBlockEntity other && other.getBlockState().getValue(TundishBlock.FACING) == facing
                ? other : null;
    }

    /**
     * Finds the next tundish on the right.
     *
     * @return the tundish, null at the end of the row
     */
    @Nullable
    public TundishBlockEntity next() {
        return neighbor(false);
    }

    /**
     * Pours metal of the furnace into the row that starts here.
     *
     * @param melt the metal
     * @param simulate true to change nothing
     * @return poured amount in mB
     */
    private int pour(FluidStack melt, boolean simulate) {
        List<TundishBlockEntity> row = new ArrayList<>();
        for (TundishBlockEntity tundish = this; tundish != null; tundish = tundish.next()) {
            row.add(tundish);
        }
        List<Integer> before = row.stream().map(TundishBlockEntity::content).toList();
        int poured = Basin.pour(row.stream().map(TundishBlockEntity::basin).toList(), melt, simulate);
        if (!simulate && poured > 0) {
            int last = 0;
            for (int at = 0; at < row.size(); at++) {
                if (row.get(at).content() != before.get(at)) {
                    last = at;
                    row.get(at).setChanged();
                }
            }
            row.subList(0, last + 1).forEach(tundish -> tundish.pass(melt));
        }
        return poured;
    }

    /**
     * Gives a number that changes with every change of the content.
     *
     * @return amount in mB, -1 if it is clogged
     */
    private int content() {
        return basin.isClogged() ? -1 : basin.amount();
    }

    /**
     * Shows metal running in on the left for a moment.
     *
     * @param melt the metal
     */
    private void pass(FluidStack melt) {
        passing = MoltenMetals.main(melt).copyWithAmount(1);
        passingTicks = AFTERGLOW;
    }

    /** Shows metal running out below and saves what is left. */
    void ran() {
        pouringTicks = POUR_AFTERGLOW;
        setChanged();
    }

    /**
     * Hands surplus metal on to the next tundish while the mold below is busy.
     *
     * @param needed amount in mB the running cast still needs
     */
    void passOn(int needed) {
        TundishBlockEntity next = next();
        if (next != null && basin.passOn(next.basin, needed)) {
            next.pass(next.basin.metal());
            next.setChanged();
            setChanged();
        }
    }

    /**
     * Gives metal away for one tick and keeps the gates and the picture of the clients up to date.
     *
     * @param level the world
     * @param pos position of the tundish
     * @param state block state of the tundish
     * @param tundish the block entity
     */
    public static void tick(Level level, BlockPos pos, BlockState state, TundishBlockEntity tundish) {
        IFluidHandler below = level.getCapability(Capabilities.FluidHandler.BLOCK, pos.below(), Direction.UP);
        if (tundish.pouringTicks > 0) {
            tundish.pouringTicks--;
        }
        if (below != null && !FluidUtil.tryFluidTransfer(below, tundish.tank, SPEED, true).isEmpty()) {
            tundish.ran();
        }
        if (tundish.passingTicks > 0 && --tundish.passingTicks == 0) {
            tundish.passing = FluidStack.EMPTY;
        }
        BlockState now = tundish.gates(state);
        if (now != state) {
            level.setBlock(pos, now, Block.UPDATE_CLIENTS);
        }
        tundish.report();
    }

    /**
     * Opens the gates to the neighbours the metal can come from or run to.
     *
     * @param state block state of the tundish
     * @return the state with its gates
     */
    private BlockState gates(BlockState state) {
        Direction facing = state.getValue(TundishBlock.FACING);
        TundishBlockEntity before = neighbor(true);
        TundishBlockEntity next = next();
        boolean fed = before != null
                || isFurnace(level.getBlockState(worldPosition.relative(TundishBlock.left(facing))), facing);
        boolean intake = before != null && before.isForeignTo(this);
        boolean nextTakesIn = next != null && isForeignTo(next);
        return state.setValue(TundishBlock.GATE_LEFT, fed && !intake)
                .setValue(TundishBlock.GATE_RIGHT, next != null && !nextTakesIn)
                .setValue(TundishBlock.BYPASS_LEFT, fed && (intake || next != null))
                .setValue(TundishBlock.BYPASS_RIGHT, next != null && (nextTakesIn || next.next() != null))
                .setValue(TundishBlock.INTAKE, intake);
    }

    /**
     * Tells whether two basins hold different metals.
     *
     * @param other the other tundish
     * @return true if neither is empty and the metals differ
     */
    private boolean isForeignTo(TundishBlockEntity other) {
        return !basin.isEmpty() && !other.basin.isEmpty()
                && !MoltenMetals.isSame(basin.metal(), other.basin.metal());
    }

    /** Tells clients when they would see a difference. */
    private void report() {
        int look = Objects.hash(basin.metal().getFluid(), basin.isClogged(),
                Math.ceilDiv(basin.amount(), LEVEL_STEP), passing.getFluid(), isPouring());
        if (look != shown) {
            shown = look;
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    /** Drops the slag of a clogged basin. */
    void dropSlag() {
        Containers.dropItemStack(level, worldPosition.getX(), worldPosition.getY(), worldPosition.getZ(),
                new ItemStack(ModItems.SLAG.get(), basin.slag()));
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        basin.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        basin.load(tag, registries);
        passing = FluidStack.parseOptional(registries, tag.getCompound(PASSING));
        pouringTicks = tag.getBoolean(POURING) ? 1 : 0;
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = saveCustomOnly(registries);
        tag.put(PASSING, passing.saveOptional(registries));
        tag.putBoolean(POURING, isPouring());
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
