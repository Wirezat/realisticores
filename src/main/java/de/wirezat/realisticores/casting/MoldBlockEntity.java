package de.wirezat.realisticores.casting;

import de.wirezat.realisticores.advancement.ModTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.items.IItemHandler;

/** Block entity of a mold: draws metal from the tundish above and holds one cast. */
public class MoldBlockEntity extends BlockEntity {
    private static final int WATCH_DISTANCE = 16;

    private final Cast cast;
    private final IItemHandler items = new Slot();

    /**
     * Creates the block entity.
     *
     * @param pos position of the mold
     * @param state block state of the mold
     */
    public MoldBlockEntity(BlockPos pos, BlockState state) {
        super(ModCasting.MOLD_BLOCK_ENTITY.get(), pos, state);
        cast = new Cast(((MoldBlock) state.getBlock()).mold());
    }

    /** Lets hoppers and pipes put in empty buckets and take out finished casts. */
    private class Slot implements IItemHandler {
        @Override
        public int getSlots() {
            return 1;
        }

        @Override
        public ItemStack getStackInSlot(int slot) {
            return cast.item();
        }

        @Override
        public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
            return insert(stack, simulate) ? stack.copyWithCount(stack.getCount() - 1) : stack;
        }

        @Override
        public ItemStack extractItem(int slot, int amount, boolean simulate) {
            ItemStack taken = cast.extract(amount, simulate);
            if (!simulate && !taken.isEmpty()) {
                update();
            }
            return taken;
        }

        @Override
        public int getSlotLimit(int slot) {
            return Item.ABSOLUTE_MAX_STACK_SIZE;
        }

        @Override
        public boolean isItemValid(int slot, ItemStack stack) {
            return stack.is(Items.BUCKET) && ((MoldBlock) getBlockState().getBlock()).mold() == Mold.BUCKET;
        }
    }

    /**
     * Gives the content.
     *
     * @return metal, finished cast or bucket
     */
    public Cast cast() {
        return cast;
    }

    /**
     * Gives the slot for hoppers and pipes.
     *
     * @return the item handler
     */
    IItemHandler items() {
        return items;
    }

    /**
     * Puts an empty bucket in.
     *
     * @param stack items to take one from
     * @param simulate true to change nothing
     * @return true if the mold takes one
     */
    boolean insert(ItemStack stack, boolean simulate) {
        boolean taken = cast.insert(stack, simulate);
        if (taken && !simulate) {
            update();
        }
        return taken;
    }

    /**
     * Takes out the finished cast or the bucket that waits.
     *
     * @return the items
     */
    ItemStack takeOut() {
        ItemStack taken = cast.takeOut();
        update();
        return taken;
    }

    /**
     * Casts for one tick on the server and lets the tundish hand on what the cast does not need.
     *
     * @param level the world
     * @param pos position of the mold
     * @param state block state of the mold
     * @param mold the block entity
     */
    public static void tick(Level level, BlockPos pos, BlockState state, MoldBlockEntity mold) {
        TundishBlockEntity tundish =
                level.getBlockEntity(pos.above()) instanceof TundishBlockEntity above ? above : null;
        boolean wasCasting = mold.cast.isCasting();
        boolean wasStalled = mold.cast.isStalled();
        int drawn = mold.cast.tick(tundish == null ? null : tundish.basin(), isBesideWater(level, pos));
        if (drawn > 0) {
            tundish.ran();
            mold.setChanged();
        }
        if (mold.cast.isCasting() != wasCasting || mold.cast.isStalled() != wasStalled) {
            mold.update();
            if (mold.cast.isFinished() && ((MoldBlock) state.getBlock()).mold() == Mold.INGOT) {
                ((ServerLevel) level).getPlayers(player -> pos.closerToCenterThan(player.position(), WATCH_DISTANCE))
                        .forEach(ModTriggers.CAST_INGOT.get()::trigger);
            }
        }
        if (tundish != null && mold.cast.isBusy()) {
            tundish.passOn(mold.cast.needed());
        }
    }

    /**
     * Lets the metal rise on the client.
     *
     * @param level the world
     * @param pos position of the mold
     * @param state block state of the mold
     * @param mold the block entity
     */
    public static void clientTick(Level level, BlockPos pos, BlockState state, MoldBlockEntity mold) {
        if (mold.cast.isCasting()) {
            mold.cast.fillUp(isBesideWater(level, pos));
        }
    }

    /**
     * Tells whether water touches a side of the mold.
     *
     * @param level the world
     * @param pos position of the mold
     * @return true for resting and running water on the same level
     */
    private static boolean isBesideWater(Level level, BlockPos pos) {
        return Direction.Plane.HORIZONTAL.stream()
                .anyMatch(side -> level.getFluidState(pos.relative(side)).is(FluidTags.WATER));
    }

    /** Saves the content and shows it to clients. */
    private void update() {
        setChanged();
        boolean bucket = ((MoldBlock) getBlockState().getBlock()).mold() == Mold.BUCKET && !cast.item().isEmpty();
        BlockState now = getBlockState().setValue(MoldBlock.BUCKET, bucket);
        level.setBlock(worldPosition, now, Block.UPDATE_CLIENTS);
        level.sendBlockUpdated(worldPosition, now, now, Block.UPDATE_CLIENTS);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        cast.save(tag, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        cast.load(tag, registries);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
