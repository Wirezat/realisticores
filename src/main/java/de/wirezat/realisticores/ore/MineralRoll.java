package de.wirezat.realisticores.ore;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.ley.Leys;
import de.wirezat.realisticores.worldgen.SplitMix64;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;


/** Deterministic random roll deciding whether a block becomes a given ore. */
public final class MineralRoll {
    private static final long SALT = 0x4D494E45524C4C21L;
    private static final double LINE_FACTOR = 2.0;

    private MineralRoll() {
    }

    /**
     * Rolls for one block and one ore. Different ores roll independently at the same position. Fantasy ores roll
     * half as high close to a ley line.
     *
     * @param seed world seed
     * @param ore id of the ore
     * @param x world X of the block
     * @param y world Y of the block
     * @param z world Z of the block
     * @return uniform value in [0, 1); the block becomes ore if it is below the ore's share
     */
    public static double roll(long seed, String ore, int x, int y, int z) {
        return roll(seed, ore, x, y, z, Leys::enriched);
    }

    /**
     * Rolls for one block and one ore of the deposits the ley lines start from or are made of, never enriched.
     *
     * @param seed world seed
     * @param ore id of the ore
     * @param x world X of the block
     * @param y world Y of the block
     * @param z world Z of the block
     * @return uniform value in [0, 1)
     */
    public static double atSource(long seed, String ore, int x, int y, int z) {
        return roll(seed, ore, x, y, z, (s, lx, lz) -> false);
    }

    /**
     * Rolls for one block and one ore, with the ley lines given.
     *
     * @param seed world seed
     * @param ore id of the ore
     * @param x world X of the block
     * @param y world Y of the block
     * @param z world Z of the block
     * @param line tells whether a ley line runs close to a column
     * @return uniform value in [0, 1), halved for a fantasy ore close to a ley line
     */
    static double roll(long seed, String ore, int x, int y, int z, LineNear line) {
        long salted = seed ^ SALT ^ SplitMix64.mix(ore.hashCode()) ^ y;
        double roll = SplitMix64.unit(SplitMix64.hash(salted, x, z));
        return Fantasy.IDS.contains(ore) && line.test(seed, x, z) ? roll / LINE_FACTOR : roll;
    }

    /** The ores that need another mod, read once from the shipped data. */
    private static final class Fantasy {
        static final Set<String> IDS = OreConfig.registry().ores().entrySet().stream()
                .filter(ore -> !ore.getValue().requires().isEmpty()).map(Map.Entry::getKey)
                .collect(Collectors.toUnmodifiableSet());
    }

    /** Tells whether a ley line runs close to a column. */
    @FunctionalInterface
    interface LineNear {
        /**
         * Tells whether a ley line runs close to a column.
         *
         * @param seed world seed
         * @param x world X
         * @param z world Z
         * @return true if the column lies close to a ley line
         */
        boolean test(long seed, int x, int z);
    }
}
