package de.wirezat.realisticores.beachplacer;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.book.Site;
import de.wirezat.realisticores.config.Scaled;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.LocateTarget;
import de.wirezat.realisticores.worldgen.CellSearch;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Beach placer: dark layers of heavy mineral sand in beach and dune sand on heavy mineral coasts. */
public final class BeachPlacer implements DepositType {
    public static final String ID = "beach_placer";
    private static final int SEARCH_LIMIT = 8000;
    public static final BeachPlacer INSTANCE = new BeachPlacer();

    private static final int STEP = 8;
    private static final int NEARBY_STEP = 16;
    private static final int CORNERS = 1 << 16;

    private BeachPlacer() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Set<String> zones() {
        return Set.of("SWASH", "BEACH", "DUNE");
    }

    @Override
    public void invalidate() {
        BeachPlacers.invalidate();
    }

    @Override
    public void carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        if (generates(OreConfig.resolved().minerals(ID))) {
            BeachPlacers.carver().carve(chunk, seed, probe, seaLevel);
        }
    }

    /**
     * Tells whether the beach placer generates at all.
     *
     * @param minerals active minerals of the beach placer
     * @return true while at least one of its ores is switched on
     */
    static boolean generates(List<ActiveMineral> minerals) {
        return minerals.stream().anyMatch(ActiveMineral::enabled);
    }

    @Override
    public Optional<Site> site(long seed, TerrainProbe probe, int x, int z) {
        return Optional.of(new Site(x, z, x, z, true));
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) -> generates(OreConfig.resolved().minerals(ID))
                ? nearest(BeachPlacers.carver(), seed, probe, origin.getX(), origin.getZ(),
                        Math.min(Scaled.reach(SEARCH_LIMIT, OreConfig.abundance(ID)), limit))
                : Optional.empty()));
    }

    /**
     * Finds a beach column with layers near a position for a map, not always the nearest one: looks at one area of
     * 128 blocks after the other and only closer where it touches a coast.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param origin position the search starts from
     * @param limit search limit in blocks
     * @return the column, Y has no meaning; empty if none was found
     */
    public static Optional<BlockPos> nearby(long seed, TerrainProbe probe, BlockPos origin, int limit) {
        if (!generates(OreConfig.resolved().minerals(ID))) {
            return Optional.empty();
        }
        BeachPlacerCarver carver = BeachPlacers.carver();
        IntBinaryOperator biomes = BeachPlacerCarver.biomes(probe);
        Memo<Long, Integer> corners = new Memo<>(CORNERS);
        IntBinaryOperator corner = (x, z) -> corners.get(ChunkPos.asLong(x, z), key -> biomes.applyAsInt(x, z));
        return CellSearch.nearest(origin.getX(), origin.getZ(),
                Math.min(Scaled.reach(SEARCH_LIMIT, OreConfig.abundance(ID)), limit),
                (minX, minZ) -> carver.field().province(seed, minX + CellSearch.CELL, minZ + CellSearch.CELL)
                        && coast(corner, minX, minZ, CellSearch.AREA),
                (minX, minZ) -> coast(corner, minX, minZ, CellSearch.CELL)
                        ? CellSearch.scan(minX, minZ, NEARBY_STEP,
                                (x, z) -> layered(carver, biomes, seed, probe, x, z))
                        : Optional.empty());
    }

    /**
     * Tells whether a square touches a coast, judged by its corners.
     *
     * @param corner kind of biome at a corner
     * @param minX west edge of the square in blocks
     * @param minZ north edge of the square in blocks
     * @param size side length of the square in blocks
     * @return true if a corner is beach or only some corners are ocean
     */
    private static boolean coast(IntBinaryOperator corner, int minX, int minZ, int size) {
        int oceans = 0;
        for (int i = 0; i < 4; i++) {
            int kind = corner.applyAsInt(minX + i % 2 * size, minZ + i / 2 * size);
            if (kind == CoastGrid.BEACH) {
                return true;
            }
            oceans += kind == CoastGrid.OCEAN ? 1 : 0;
        }
        return oceans % 4 != 0;
    }

    /**
     * Tells whether a beach column has layers, from biomes and noise only.
     *
     * @param carver the carver with field and coast grid
     * @param biomes kind of biome of a column
     * @param seed world seed
     * @param probe reader for the biomes
     * @param x world X
     * @param z world Z
     * @return true if the column has layers
     */
    private static boolean layered(BeachPlacerCarver carver, IntBinaryOperator biomes, long seed, TerrainProbe probe,
            int x, int z) {
        BeachField field = carver.field();
        return field.province(seed, x, z) && biomes.applyAsInt(x, z) == CoastGrid.BEACH
                && field.layers(seed, x, z, carver.coast(seed, probe, x, z), field.params().openRise() + 1).length > 0;
    }

    /**
     * Searches outwards in rings for the nearest beach column with layers, from biomes and noise only.
     *
     * @param carver the carver with field and coast grid
     * @param seed world seed
     * @param probe reader for the biomes
     * @param x start X
     * @param z start Z
     * @param radius farthest distance in blocks
     * @return the column, or empty if none lies within the radius
     */
    static Optional<BlockPos> nearest(BeachPlacerCarver carver, long seed, TerrainProbe probe, int x, int z,
            int radius) {
        IntBinaryOperator biomes = BeachPlacerCarver.biomes(probe);
        for (int ring = 0; ring <= radius; ring += STEP) {
            int side = Math.max(1, ring / STEP * 2);
            for (int k = 0; k < side * 4; k++) {
                int edge = k / side;
                int along = -ring + (k % side) * STEP;
                int cx = x + (edge == 0 ? along : edge == 1 ? ring : edge == 2 ? -along : -ring);
                int cz = z + (edge == 0 ? -ring : edge == 1 ? along : edge == 2 ? ring : -along);
                if (layered(carver, biomes, seed, probe, cx, cz)) {
                    return Optional.of(new BlockPos(cx, 0, cz));
                }
            }
        }
        return Optional.empty();
    }
}
