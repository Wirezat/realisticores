package de.wirezat.realisticores.worldgen;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;

/** Tells the ground of a column apart from low plants standing on it. */
public final class Ground {
    private Ground() {
    }

    /**
     * Tells whether a block is a low plant one can walk through, such as grass or a flower.
     *
     * @param state block state
     * @return true for blocks without collision that are neither air, fluid nor snow
     */
    static boolean isPlant(BlockState state) {
        return !state.isAir() && state.getFluidState().isEmpty() && !state.is(BlockTags.SNOW)
                && state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).isEmpty();
    }

    /**
     * Tells whether a block is a low plant one block high.
     *
     * @param state block state
     * @return true for low plants other than two-block-high ones
     */
    private static boolean isSinglePlant(BlockState state) {
        return isPlant(state) && !(state.getBlock() instanceof DoublePlantBlock);
    }

    /**
     * Finds where loose pieces lie on a column: on top of the ground, in place of a single low plant.
     *
     * @param level the world being generated
     * @param x world X
     * @param z world Z
     * @return the position above the ground, empty if it is taken or the ground is ice or snow
     */
    public static Optional<BlockPos> pieceSpot(WorldGenLevel level, int x, int z) {
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), z);
        if (isSinglePlant(level.getBlockState(pos.below()))) {
            pos = pos.below();
        }
        BlockState here = level.getBlockState(pos);
        if (!here.isAir() && !isSinglePlant(here)) {
            return Optional.empty();
        }
        BlockState ground = level.getBlockState(pos.below());
        return ground.is(BlockTags.ICE) || ground.is(BlockTags.SNOW) ? Optional.empty() : Optional.of(pos);
    }
}
