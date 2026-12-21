package de.wirezat.realisticores.fantasy;

import de.wirezat.realisticores.ModBlocks;
import java.util.Optional;
import java.util.function.IntFunction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Decides whether prometheum grows under a root soil block and which tuber stage comes next. */
public final class PrometheumGrowth {
    private PrometheumGrowth() {
    }

    /**
     * Checks for plants above a root soil block.
     *
     * @param above block {@code k} blocks above the root soil, {@code k} from 1
     * @param maxHeight highest block searched
     * @return true if a leaf, log, sapling, vine or hanging root lies within {@code maxHeight} blocks above
     */
    public static boolean planted(IntFunction<BlockState> above, int maxHeight) {
        for (int k = 1; k <= maxHeight; k++) {
            BlockState state = above.apply(k);
            if (state.is(BlockTags.LEAVES) || state.is(BlockTags.LOGS) || state.is(BlockTags.SAPLINGS)
                    || state.is(Blocks.VINE) || state.is(Blocks.CAVE_VINES) || state.is(Blocks.CAVE_VINES_PLANT)
                    || state.is(Blocks.HANGING_ROOTS)) {
                return true;
            }
        }
        return false;
    }

    /**
     * Finds the state that replaces the block below a root soil block.
     *
     * @param below block directly below the root soil
     * @return a fresh tuber for air, the next age for an unripe tuber; empty for a ripe tuber or anything else
     */
    public static Optional<BlockState> next(BlockState below) {
        if (below.isAir()) {
            return Optional.of(ModBlocks.PROMETHEUM_TUBER.get().defaultBlockState());
        }
        if (!below.is(ModBlocks.PROMETHEUM_TUBER)) {
            return Optional.empty();
        }
        int age = below.getValue(PrometheumTuberBlock.AGE);
        return age < PrometheumTuberBlock.MAX_AGE ? Optional.of(below.setValue(PrometheumTuberBlock.AGE, age + 1))
                : Optional.empty();
    }
}
