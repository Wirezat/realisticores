package de.wirezat.realisticores.placer;

import de.wirezat.realisticores.worldgen.SplitMix64;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Decides per column whether a placer forms: a host at a trap, on a trail dense enough. */
public final class PlacerSite {
    private static final long DEPTH_SALT = 0x5EED_D3E9L;

    private PlacerSite() {
    }

    /**
     * What a column looks like.
     *
     * @param top top solid block
     * @param waterDepth blocks of water above it, also under ice
     * @param heightHere ground height of the column
     * @param heightUp ground height a slope distance upstream along the trail
     * @param heightDown ground height a slope distance downstream along the trail
     */
    public record Column(Block top, int waterDepth, int heightHere, int heightUp, int heightDown) {
    }

    /**
     * Chance of one mineral to form a placer in a column.
     *
     * @param indicator indicator id
     * @param value chance from 0 to 1
     * @param maxSeaDepth deepest water in blocks the trail of the mineral reaches
     */
    public record Chance(String indicator, double value, double maxSeaDepth) {
        /**
         * Rates a mineral at a column.
         *
         * @param indicator indicator id
         * @param density density relative to the deposit, 0 to 1
         * @param share placer share of the mineral
         * @param oreOn whether the ore switch tied to the placer is on
         * @param maxSeaDepth deepest water the trail reaches
         * @param params placer settings
         * @return density times share; 0 below the least density or with the ore switched off
         */
        public static Chance of(String indicator, double density, double share, boolean oreOn, double maxSeaDepth,
                PlacerParams params) {
            return new Chance(indicator, oreOn && density >= params.minDensity() ? density * share : 0.0,
                    maxSeaDepth);
        }
    }

    /**
     * Tells whether a block is the ground itself rather than a tree, ice or water standing on it.
     *
     * @param state block state
     * @return false for logs, leaves, ice and fluids
     */
    public static boolean isGround(BlockState state) {
        return !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES) && !state.is(BlockTags.ICE)
                && state.getFluidState().isEmpty();
    }

    /**
     * Tells whether a column is a trap where heavy grains settle.
     *
     * @param column the column
     * @param params placer settings
     * @return true for gravel or sand under water or below a slope break
     */
    public static boolean trap(Column column, PlacerParams params) {
        if (column.top() != Blocks.GRAVEL && column.top() != Blocks.SAND) {
            return false;
        }
        return column.waterDepth() > 0 || column.heightUp() - column.heightHere() >= params.slopeDrop()
                && column.heightHere() - column.heightDown() <= params.flatDrop();
    }

    /**
     * Picks the mineral of a placer in a column. The likeliest mineral keeps its full chance, rarer ones add theirs.
     *
     * @param column the column
     * @param chances chance of each mineral whose trail reaches the column
     * @param params placer settings
     * @param seed world seed
     * @param x world X of the column
     * @param z world Z of the column
     * @return indicator id of the placer, empty if none forms
     */
    public static Optional<String> pick(Column column, List<Chance> chances, PlacerParams params, long seed, int x,
            int z) {
        if (!trap(column, params)) {
            return Optional.empty();
        }
        List<Chance> ranked = chances.stream()
                .filter(chance -> chance.value() > 0.0 && column.waterDepth() <= chance.maxSeaDepth())
                .sorted(Comparator.comparingDouble(Chance::value).reversed().thenComparing(Chance::indicator)).toList();
        double roll = SplitMix64.unit(SplitMix64.hash(seed, x, z));
        for (Chance chance : ranked) {
            roll -= chance.value();
            if (roll < 0.0) {
                return Optional.of(chance.indicator());
            }
        }
        return Optional.empty();
    }

    /**
     * Gives how many host blocks a placer replaces from the top down; each further block has half the chance.
     *
     * @param seed world seed
     * @param x world X of the column
     * @param z world Z of the column
     * @param params placer settings
     * @return 1 to the configured depth
     */
    public static int depth(long seed, int x, int z, PlacerParams params) {
        double roll = SplitMix64.unit(SplitMix64.hash(seed ^ DEPTH_SALT, x, z));
        int depth = 1;
        for (double limit = 0.5; depth < params.depth() && roll < limit; limit /= 2.0) {
            depth++;
        }
        return depth;
    }
}
