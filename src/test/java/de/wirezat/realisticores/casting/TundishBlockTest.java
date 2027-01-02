package de.wirezat.realisticores.casting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.junit.jupiter.api.Test;

class TundishBlockTest {
    private record World(Map<BlockPos, BlockState> blocks) implements BlockGetter {
        @Override
        public BlockEntity getBlockEntity(BlockPos pos) {
            return null;
        }

        @Override
        public BlockState getBlockState(BlockPos pos) {
            return blocks.getOrDefault(pos, Blocks.AIR.defaultBlockState());
        }

        @Override
        public FluidState getFluidState(BlockPos pos) {
            return getBlockState(pos).getFluidState();
        }

        @Override
        public int getHeight() {
            return 16;
        }

        @Override
        public int getMinBuildHeight() {
            return 0;
        }
    }

    private static BlockState looking(Block block, Direction facing) {
        return block.defaultBlockState().setValue(TundishBlock.FACING, facing);
    }

    private static Direction placed(Map<BlockPos, BlockState> blocks) {
        return TundishBlock.facing(new World(blocks), BlockPos.ZERO, Direction.NORTH);
    }

    @Test
    void takesTheDirectionOfTheFurnaceItCanTakeMetalFrom() {
        BlockState furnace = looking(ModBlocks.CRUCIBLE.get(), Direction.EAST);
        BlockState tundish = looking(ModBlocks.TUNDISH.get(), Direction.SOUTH);
        assertEquals(Direction.NORTH, placed(Map.of()));
        assertEquals(Direction.SOUTH, placed(Map.of(BlockPos.ZERO.north(), tundish)));
        assertEquals(Direction.EAST,
                placed(Map.of(BlockPos.ZERO.north(), tundish, BlockPos.ZERO.south(), furnace)));
    }

    @Test
    void runningWaterDoesNotWashThemAway() {
        for (Mold mold : Mold.values()) {
            assertTrue(ModBlocks.MOLDS.get(mold).get().defaultBlockState().blocksMotion(), mold.name());
        }
        assertTrue(ModBlocks.TUNDISH.get().defaultBlockState().blocksMotion());
    }
}
