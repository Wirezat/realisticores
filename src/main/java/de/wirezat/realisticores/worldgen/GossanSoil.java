package de.wirezat.realisticores.worldgen;

import de.wirezat.realisticores.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Rusty soil over weathered sulfide ore. */
public final class GossanSoil {
    private static final double WAVELENGTH = 8.0;
    private static final int DEPTH = 5;

    private GossanSoil() {
    }

    /**
     * Replaces the soil above a gossan cap with gossan or coarse dirt, clearing plants on bare gossan.
     *
     * @param chunk the chunk
     * @param pos reusable position
     * @param s noise seed of the deposit
     * @param x world X
     * @param z world Z
     * @param rockY Y of the highest deposit rock in the column
     * @param surfaceY terrain height of the column
     */
    public static void stain(ChunkAccess chunk, BlockPos.MutableBlockPos pos, long s, int x, int z, int rockY,
            int surfaceY) {
        BlockState stain = ValueNoise.sample2(s + 9, x, z, WAVELENGTH) > 0
                ? ModBlocks.GOSSAN.get().defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState();
        for (int y = Math.max(rockY + 1, surfaceY - DEPTH); y <= surfaceY; y++) {
            if (chunk.getBlockState(pos.set(x, y, z)).is(BlockTags.DIRT)) {
                chunk.setBlockState(pos, stain, false);
            }
        }
        if (stain.is(ModBlocks.GOSSAN.get()) && chunk.getBlockState(pos.set(x, surfaceY + 1, z)).canBeReplaced()
                && chunk.getFluidState(pos).isEmpty()) {
            chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), false);
        }
    }
}
