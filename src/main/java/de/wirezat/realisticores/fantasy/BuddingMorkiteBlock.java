package de.wirezat.realisticores.fantasy;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.material.Fluids;

/** A seam block that grows morkite buds into adjacent air or water, like budding amethyst. */
public class BuddingMorkiteBlock extends Block {
    private static final int GROWTH_CHANCE = 5;

    /**
     * Creates the block.
     *
     * @param properties block properties, with random ticks
     */
    public BuddingMorkiteBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected void randomTick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (random.nextInt(GROWTH_CHANCE) != 0) {
            return;
        }
        Direction direction = Direction.getRandom(random);
        BlockPos target = pos.relative(direction);
        BlockState neighbour = level.getBlockState(target);
        if (neighbour.hasProperty(BlockStateProperties.FACING)
                && neighbour.getValue(BlockStateProperties.FACING) != direction) {
            return;
        }
        MorkiteGrowth.next(neighbour).ifPresent(bud -> level.setBlockAndUpdate(target,
                bud.defaultBlockState().setValue(BlockStateProperties.FACING, direction)
                        .setValue(BlockStateProperties.WATERLOGGED,
                                neighbour.getFluidState().getType() == Fluids.WATER)));
    }
}
