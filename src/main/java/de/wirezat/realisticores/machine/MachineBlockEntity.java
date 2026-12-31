package de.wirezat.realisticores.machine;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.Connection;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** A machine that tells clients what it is doing. */
public abstract class MachineBlockEntity extends BlockEntity {
    private static final String RUN = "Run";

    private final RunSignal signal = new RunSignal();
    private final RunClock clock = new RunClock();
    private MachineRun run = MachineRun.IDLE;

    /**
     * Creates the block entity.
     *
     * @param type type of the block entity
     * @param pos position of the machine
     * @param state block state of the machine
     */
    protected MachineBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /**
     * Gives the clock that counts the run.
     *
     * @return the clock, only set on the client
     */
    public RunClock clock() {
        return clock;
    }

    /**
     * Takes over what the machine does in this tick and tells clients about turning points.
     *
     * @param now the run
     */
    protected void report(MachineRun now) {
        run = now;
        if (signal.changed(now) && level != null) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put(RUN, run.save());
        return tag;
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void handleUpdateTag(CompoundTag tag, HolderLookup.Provider registries) {
        clock.set(MachineRun.load(tag.getCompound(RUN)), level == null ? 0 : level.getGameTime());
    }

    @Override
    public void onDataPacket(Connection connection, ClientboundBlockEntityDataPacket packet,
            HolderLookup.Provider registries) {
        handleUpdateTag(packet.getTag(), registries);
    }
}
