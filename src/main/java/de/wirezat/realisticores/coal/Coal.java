package de.wirezat.realisticores.coal;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;

/** Shared generator objects of coal basin generation, rebuilt whenever the config changes. */
public final class Coal {
    private static final int MAX_CANDIDATES = 300;
    private static final int CACHE_LIMIT = 4096;
    private static final double RIM = 0.95;
    private static final int RIM_STEP = 8;
    private static final int RIM_DIRECTIONS = 16;

    private static volatile State state;

    private Coal() {
    }

    private record State(CoalParams params, CoalOres.Seams seams, BasinGenerator generator, SeamModel model,
            SurfaceHint surface, Accessories accessories, Memo<Basin, Optional<ResolvedBasin>> basins) {
    }

    /**
     * Gives the shared generator objects, building them from the config on first use.
     *
     * @return the current state
     */
    private static State state() {
        State current = state;
        if (current == null) {
            CoalParams params = CoalConfig.params();
            current = new State(params, CoalOres.Seams.of(OreConfig.resolved().minerals(CoalBasin.ID)),
                    new BasinGenerator(params), new SeamModel(params),
                    new SurfaceHint(params.surface()), new Accessories(params.accessories()), new Memo<>(CACHE_LIMIT));
            state = current;
        }
        return current;
    }

    /** Drops the cached objects and measured basins so the next use rebuilds them. */
    public static void invalidate() {
        state = null;
    }

    /**
     * Returns the active generation parameters.
     *
     * @return parameters read from the config
     */
    public static CoalParams params() {
        return state().params();
    }

    /**
     * Returns what the basin places for the current ore selection.
     *
     * @return seam blocks, coal ranks and accompanying minerals
     */
    public static CoalOres.Seams seams() {
        return state().seams();
    }

    /**
     * Returns the shared layer model.
     *
     * @return model for the active parameters
     */
    public static SeamModel model() {
        return state().model();
    }

    /**
     * Returns the shared rule for loose coal and coaly soil.
     *
     * @return rule for the active parameters
     */
    public static SurfaceHint surface() {
        return state().surface();
    }

    /**
     * Returns the shared rules for the minerals that accompany the coal.
     *
     * @return rules for the active parameters
     */
    public static Accessories accessories() {
        return state().accessories();
    }

    /**
     * Lists the basins with coal that may touch an area, measuring the terrain of each one on first use.
     *
     * @param seed world seed
     * @param probe terrain source
     * @param minX west edge of the area in blocks
     * @param minZ north edge of the area in blocks
     * @param maxX east edge of the area in blocks
     * @param maxZ south edge of the area in blocks
     * @return basins outside high mountains
     */
    public static List<ResolvedBasin> basinsNear(long seed, TerrainProbe probe, int minX, int minZ, int maxX,
            int maxZ) {
        State current = state();
        return resolved(current, probe, current.generator().basinsNear(seed, minX, minZ, maxX, maxZ).stream())
                .toList();
    }

    /**
     * Finds the basin of a type nearest to a position, measuring basins from near to far.
     *
     * @param seed world seed
     * @param probe terrain source
     * @param type wanted type
     * @param x world X
     * @param z world Z
     * @param radius search limit in blocks
     * @return the nearest basin of that type, empty if none is among the nearest candidates
     */
    public static Optional<ResolvedBasin> nearest(long seed, TerrainProbe probe, BasinType type, int x, int z,
            int radius) {
        State current = state();
        Stream<Basin> candidates = byDistance(current, seed, x, z, radius)
                .filter(basin -> type == BasinType.FOLDED || basin.rolledType() == type)
                .limit(MAX_CANDIDATES);
        return resolved(current, probe, candidates).filter(basin -> basin.type() == type).findFirst();
    }

    /**
     * Finds a point on the rim of the nearest basin of any type, on land if one of the tried directions has land.
     *
     * @param seed world seed
     * @param probe terrain source
     * @param x world X
     * @param z world Z
     * @param radius search limit in blocks
     * @param random source of the directions
     * @return the rim point, Y has no meaning; empty if no basin is among the nearest candidates
     */
    public static Optional<BlockPos> nearestRim(long seed, TerrainProbe probe, int x, int z, int radius,
            RandomSource random) {
        State current = state();
        return resolved(current, probe, byDistance(current, seed, x, z, radius).limit(MAX_CANDIDATES)).findFirst()
                .map(found -> rim(found.basin(), current.params().basin(), probe, random));
    }

    /**
     * Walks outwards from the centre of a basin to its rim, in up to 16 random directions until the rim is on land.
     *
     * @param basin the basin
     * @param params outline settings
     * @param probe terrain source
     * @param random source of the directions
     * @return the first rim point on land, or the last one tried
     */
    private static BlockPos rim(Basin basin, CoalParams.BasinParams params, TerrainProbe probe,
            RandomSource random) {
        BlockPos rim = BlockPos.ZERO;
        for (int i = 0; i < RIM_DIRECTIONS; i++) {
            double angle = random.nextDouble() * 2.0 * Math.PI;
            int distance = 0;
            do {
                distance += RIM_STEP;
                rim = BlockPos.containing(basin.x() + Math.cos(angle) * distance, 0,
                        basin.z() + Math.sin(angle) * distance);
            } while (basin.edgeDistance(rim.getX(), rim.getZ(), params) < RIM);
            if (probe.land(rim.getX(), rim.getZ())) {
                break;
            }
        }
        return rim;
    }

    /**
     * Lists the basins around a position from near to far.
     *
     * @param current current state
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param radius search limit in blocks
     * @return the basins, not yet measured
     */
    private static Stream<Basin> byDistance(State current, long seed, int x, int z, int radius) {
        return current.generator().basinsNear(seed, x - radius, z - radius, x + radius, z + radius).stream()
                .sorted(Comparator.comparingDouble(basin -> Math.hypot(basin.x() - x, basin.z() - z)));
    }

    /**
     * Measures the terrain of basins, caching each one.
     *
     * @param current current state
     * @param probe terrain source
     * @param basins basins to measure
     * @return the basins outside high mountains
     */
    private static Stream<ResolvedBasin> resolved(State current, TerrainProbe probe, Stream<Basin> basins) {
        return basins.flatMap(basin -> current.basins().get(basin,
                key -> resolve(basin, probe, current.params())).stream());
    }

    /**
     * Measures the terrain of a basin and lays out its seams.
     *
     * @param basin the basin
     * @param probe terrain source
     * @param params generation settings
     * @return the basin with its type and layout, empty in high mountains
     */
    private static Optional<ResolvedBasin> resolve(Basin basin, TerrainProbe probe, CoalParams params) {
        BasinSite site = BasinSite.measure(basin, probe, params.relief());
        if (site.mountain(params.relief())) {
            return Optional.empty();
        }
        BasinType type = site.type(basin, params.relief());
        return Optional.of(new ResolvedBasin(basin, type, site.datum(), BasinLayout.of(basin, type, params)));
    }
}
