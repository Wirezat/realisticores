package de.wirezat.realisticores.fantasy;

import de.wirezat.realisticores.ModBlocks;
import java.util.Optional;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Decides which morkite crystal stage grows next to a budding block. */
public final class MorkiteGrowth {
    private MorkiteGrowth() {
    }

    /**
     * Finds the crystal that grows in place of a neighbour of a budding block.
     *
     * @param neighbour block next to the budding block
     * @return small bud for air or a water source, the next stage for a bud; empty for a cluster or anything else
     */
    public static Optional<Block> next(BlockState neighbour) {
        if (neighbour.isAir() || neighbour.is(Blocks.WATER) && neighbour.getFluidState().getAmount() == 8) {
            return Optional.of(ModBlocks.SMALL_MORKITE_BUD.get());
        }
        if (neighbour.is(ModBlocks.SMALL_MORKITE_BUD)) {
            return Optional.of(ModBlocks.MEDIUM_MORKITE_BUD.get());
        }
        if (neighbour.is(ModBlocks.MEDIUM_MORKITE_BUD)) {
            return Optional.of(ModBlocks.LARGE_MORKITE_BUD.get());
        }
        return neighbour.is(ModBlocks.LARGE_MORKITE_BUD) ? Optional.of(ModBlocks.MORKITE_CLUSTER.get())
                : Optional.empty();
    }
}
