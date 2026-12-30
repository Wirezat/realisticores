package de.wirezat.realisticores.saltpan;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.book.Site;
import de.wirezat.realisticores.config.Scaled;
import de.wirezat.realisticores.evaporite.EvaporiteGenerator;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.LocateTarget;
import de.wirezat.realisticores.worldgen.CellSearch;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Salt pans: a salt crust over gypsum on flat dry lowland, inland with lithium and nitratine patches. */
public final class SaltPan implements DepositType {
    public static final String ID = "salt_pan";
    public static final SaltPan INSTANCE = new SaltPan();
    public static final String CRUST = "CRUST";
    public static final String CRUST_INLAND = "CRUST_INLAND";
    public static final String PAN_GYPSUM = "PAN_GYPSUM";
    private static final int SEARCH_LIMIT = 17000;
    private static final int SEARCH_POINTS = 32112;
    private static final int CELL_STEP = 4;

    private SaltPan() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Set<String> zones() {
        return Set.of(CRUST, CRUST_INLAND, PAN_GYPSUM);
    }

    @Override
    public void invalidate() {
        SaltPans.invalidate();
    }

    @Override
    public void carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        SaltPans.carver().carve(chunk, seed, probe, seaLevel);
    }

    @Override
    public Optional<Site> site(long seed, TerrainProbe probe, int x, int z) {
        return Optional.of(new Site(x, z, x, z, true));
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) ->
                nearest(seed, probe, origin.getX(), origin.getZ(),
                        Math.min(Scaled.reach(SEARCH_LIMIT, OreConfig.abundance(ID)), limit))));
    }

    /**
     * Finds a crust column near a position for a map, not always the nearest one: looks at one area of 128 blocks
     * after the other and only closer where its middle is dry.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param origin position the search starts from
     * @param limit search limit in blocks
     * @return the column, Y has no meaning; empty if none was found
     */
    public static Optional<BlockPos> nearby(long seed, TerrainProbe probe, BlockPos origin, int limit) {
        SaltPanCarver carver = SaltPans.carver();
        return CellSearch.nearest(origin.getX(), origin.getZ(),
                Math.min(Scaled.reach(SEARCH_LIMIT, OreConfig.abundance(ID)), limit),
                (minX, minZ) -> EvaporiteGenerator.dryAt(probe, minX + CellSearch.CELL, minZ + CellSearch.CELL),
                (minX, minZ) -> carver.area().pan(seed, probe, minX + CellSearch.CELL / 2, minZ + CellSearch.CELL / 2)
                        ? CellSearch.scan(minX, minZ, CELL_STEP, (x, z) -> crusted(carver, seed, probe, x, z))
                        : Optional.empty());
    }

    /**
     * Tells whether a column carries a crust, asking the noise before the terrain.
     *
     * @param carver the salt pan carver with its field and area rules
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return true if the carver writes a crust into this column
     */
    private static boolean crusted(SaltPanCarver carver, long seed, TerrainProbe probe, int x, int z) {
        PanColumn column = carver.column(seed, probe, x, z, probe.seaLevel() + 1, false);
        return carver.field().crust(seed, x, z, column).isPresent() && crustAt(carver, seed, probe, x, z);
    }

    /**
     * Tells whether a column would carry a crust, judged without the generated chunk; asks the biome before any
     * terrain height.
     *
     * @param carver the salt pan carver with its field and area rules
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return true if the carver writes a crust into this column
     */
    static boolean crustAt(SaltPanCarver carver, long seed, TerrainProbe probe, int x, int z) {
        if (!EvaporiteGenerator.dryAt(probe, x, z) || carver.area().factor(seed, probe, x, z) <= 0.0) {
            return false;
        }
        int ground = carver.area().ground(seed, probe, x, z);
        PanColumn column = carver.column(seed, probe, x, z, ground, ground < probe.seaLevel() - 1);
        return carver.field().crust(seed, x, z, column).isPresent();
    }

    /**
     * Walks the edges of square rings of pan grid points around a position until the cell of a lowland grid point
     * holds a crust column; asks the biome before any terrain height and gives up after {@code SEARCH_POINTS} dry
     * grid points, more for a rarer abundance.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X of the centre
     * @param z world Z of the centre
     * @param radius search limit in blocks
     * @return the first crust column found, Y has no meaning; empty if none lies within the radius or the budget
     */
    static Optional<BlockPos> nearest(long seed, TerrainProbe probe, int x, int z, int radius) {
        SaltPanCarver carver = SaltPans.carver();
        int g = SaltPanConfig.params().grid();
        int ox = Math.floorDiv(x, g) * g;
        int oz = Math.floorDiv(z, g) * g;
        double budget = SEARCH_POINTS / Math.min(1.0, OreConfig.abundance(ID));
        int dry = 0;
        for (int ring = 0; ring <= radius; ring += g) {
            int side = Math.max(1, ring / g * 2);
            for (int k = 0; k < side * 4; k++) {
                int edge = k / side;
                int along = -ring + (k % side) * g;
                int cx = ox + (edge == 0 ? along : edge == 1 ? ring : edge == 2 ? -along : -ring);
                int cz = oz + (edge == 0 ? -ring : edge == 1 ? along : edge == 2 ? ring : -along);
                if (!EvaporiteGenerator.dryAt(probe, cx, cz)) {
                    continue;
                }
                if (++dry > budget) {
                    return Optional.empty();
                }
                if (!carver.area().pan(seed, probe, cx, cz)) {
                    continue;
                }
                for (int sx = cx; sx < cx + g; sx += CELL_STEP) {
                    for (int sz = cz; sz < cz + g; sz += CELL_STEP) {
                        if (crusted(carver, seed, probe, sx, sz)) {
                            return Optional.of(new BlockPos(sx, 0, sz));
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }
}
