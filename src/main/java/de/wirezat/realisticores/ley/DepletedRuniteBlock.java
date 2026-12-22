package de.wirezat.realisticores.ley;

import de.wirezat.realisticores.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Barren rock left where runite was mined; it turns back into runite ore after a long while. */
public class DepletedRuniteBlock extends Block {
    private static final int REGROW_ONE_IN = 200;

    /**
     * Creates the block.
     *
     * @param properties block properties, with random ticks
     */
    public DepletedRuniteBlock(Properties properties) {
        super(properties);
    }

    /**
     * Rolls whether the rock regrows on one random tick.
     *
     * @param random random source of the tick
     * @return true with a chance of 1 in 200
     */
    public static boolean regrows(RandomSource random) {
        return random.nextInt(REGROW_ONE_IN) == 0;
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (regrows(random)) {
            level.setBlockAndUpdate(pos, ModBlocks.LEY_RUNITE_ORE.get().defaultBlockState());
        }
    }
}
