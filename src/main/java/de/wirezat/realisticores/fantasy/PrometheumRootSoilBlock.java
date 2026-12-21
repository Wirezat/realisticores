package de.wirezat.realisticores.fantasy;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Root soil that grows prometheum tubers below it while plants stand above it. */
public class PrometheumRootSoilBlock extends Block {
    private static final int GROWTH_CHANCE = 15;
    private static final int PLANT_RANGE = 32;

    /**
     * Creates the block.
     *
     * @param properties block properties, with random ticks
     */
    public PrometheumRootSoilBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(GROWTH_CHANCE) != 0
                || !PrometheumGrowth.planted(k -> level.getBlockState(pos.above(k)), PLANT_RANGE)) {
            return;
        }
        PrometheumGrowth.next(level.getBlockState(pos.below()))
                .ifPresent(grown -> level.setBlockAndUpdate(pos.below(), grown));
    }
}
