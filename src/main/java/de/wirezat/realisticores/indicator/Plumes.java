package de.wirezat.realisticores.indicator;

import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.Surveys;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ForkJoinPool;
import java.util.function.Predicate;
import java.util.function.ToDoubleFunction;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * The traced indicator trails of one deposit kind, traced on demand on a thread pool shared by all kinds.
 *
 * @param <S> kind of deposit
 */
public final class Plumes<S extends TrailSource> {
    private static final ForkJoinPool TRACERS =
            new ForkJoinPool(Math.max(1, Runtime.getRuntime().availableProcessors() / 2));
    private static final int SPOT_SEARCH_MARGIN = 300;
    private static final int CACHE_LIMIT = 4096;
    private static final int MAX_TRIES = 32;
    private static final double[] SPOT_DISTANCES = {250.0, 150.0};

    private final PlumeParams params;
    private final int areaSize;
    private final Finder<S> finder;
    private final Memo<S, CompletableFuture<PlumePath<S>>> paths = new Memo<>(CACHE_LIMIT);
    private final Memo<S, Double> factors = new Memo<>(CACHE_LIMIT);

    /**
     * Lists the deposits of one kind in an area.
     *
     * @param <S> kind of deposit
     */
    @FunctionalInterface
    public interface Finder<S> {
        /**
         * Lists the deposits whose centre may lie in a rectangle.
         *
         * @param seed world seed
         * @param probe terrain and climate source
         * @param minX west edge in blocks
         * @param minZ north edge in blocks
         * @param maxX east edge in blocks
         * @param maxZ south edge in blocks
         * @return the deposits
         */
        List<S> near(long seed, TerrainProbe probe, int minX, int minZ, int maxX, int maxZ);
    }

    /**
     * Creates an empty trail store.
     *
     * @param params trail settings
     * @param areaSize edge of the area in blocks whose deposits share one flow direction on flat terrain
     * @param finder lists the deposits of an area
     */
    public Plumes(PlumeParams params, int areaSize, Finder<S> finder) {
        this.params = params;
        this.areaSize = areaSize;
        this.finder = finder;
    }

    /**
     * Collects the trails that can reach an area, tracing missing ones on the trail pool.
     *
     * @param seed world seed
     * @param probe terrain and climate source, read from the pool's threads
     * @param seaLevel Y of the sea surface
     * @param minX west edge of the area in blocks
     * @param minZ north edge of the area in blocks
     * @param maxX east edge of the area in blocks
     * @param maxZ south edge of the area in blocks
     * @return future of the trails of all deposits close enough to the area
     */
    public CompletableFuture<List<PlumePath<S>>> reaching(long seed, TerrainProbe probe, int seaLevel, int minX,
            int minZ, int maxX, int maxZ) {
        return CompletableFuture.supplyAsync(() -> collect(seed, probe, seaLevel, minX, minZ, maxX, maxZ), TRACERS);
    }

    /**
     * Picks a trail point for a map in the background: where the strongest trail comes from a wanted deposit and no
     * deposit is near, else closer to a deposit, else on any trail.
     *
     * @param seed world seed
     * @param probe terrain and climate source, read from background threads
     * @param seaLevel Y of the sea surface
     * @param sources deposits to try, in this order
     * @param pick random number that selects one of the suitable points
     * @param wanted tells which deposits the map should lead to
     * @return future of the point, empty if no trail has one
     */
    public CompletableFuture<Optional<Plume.Spot>> mapSpot(long seed, TerrainProbe probe, int seaLevel,
            List<S> sources, int pick, Predicate<? super S> wanted) {
        return CompletableFuture.supplyAsync(() -> {
            List<PlumePath<S>> own = sources.parallelStream()
                    .map(source -> path(seed, source, probe, seaLevel)).toList();
            Optional<Plume.Spot> any = Optional.empty();
            for (double distance : SPOT_DISTANCES) {
                for (PlumePath<S> path : own) {
                    List<Plume.Spot> spots = Plume.mapSpots(path, sourcesAround(seed, probe, path), distance, probe,
                            seaLevel, params);
                    List<Plume.Spot> good = spots.isEmpty() ? spots : Plume.keepFrom(spots,
                            collect(seed, probe, seaLevel, minOf(path.xs()), minOf(path.zs()), maxOf(path.xs()),
                                    maxOf(path.zs())), params, wanted);
                    if (!good.isEmpty()) {
                        return Optional.of(good.get(Math.floorMod(pick, good.size())));
                    }
                    if (any.isEmpty() && !spots.isEmpty()) {
                        any = Optional.of(spots.get(Math.floorMod(pick, spots.size())));
                    }
                }
            }
            return any;
        }, Surveys.mapExecutor());
    }

    /**
     * Picks a trail point for a map in the background, from the nearest deposit whose trail has one on
     * land, else from the nearest deposit.
     *
     * @param seed world seed
     * @param probe terrain and climate source, read from background threads
     * @param seaLevel Y of the sea surface
     * @param x world X the search starts from
     * @param z world Z the search starts from
     * @param limit search radius in blocks
     * @param pick random number that selects one of the suitable points
     * @return future of the point, empty if no deposit lies within the radius
     */
    public CompletableFuture<Optional<Plume.Spot>> mapSpotNear(long seed, TerrainProbe probe, int seaLevel, int x,
            int z, int limit, int pick) {
        return firstMapSpot(seed, probe, seaLevel, nearestFirst(finder, source -> Math.hypot(source.x() - x,
                source.z() - z), areaSize, seed, probe, x, z, limit), pick);
    }

    /**
     * Picks a trail point for a map in the background, from the first deposit whose trail has one on land,
     * else from the first deposit.
     *
     * @param seed world seed
     * @param probe terrain and climate source, read from background threads
     * @param seaLevel Y of the sea surface
     * @param sources deposits in the order to try them, read one by one on the pool
     * @param pick random number that selects one of the suitable points
     * @return future of the point, empty without deposits
     */
    public CompletableFuture<Optional<Plume.Spot>> firstMapSpot(long seed, TerrainProbe probe, int seaLevel,
            Stream<S> sources, int pick) {
        return CompletableFuture.supplyAsync(() -> {
            List<S> tried = new ArrayList<>();
            return sources.limit(MAX_TRIES).peek(tried::add)
                    .flatMap(source -> spot(seed, source, probe, seaLevel, pick).stream()).findFirst()
                    .or(() -> tried.stream().findFirst().map(source -> spotAtSea(seed, source, probe, seaLevel, pick)));
        }, Surveys.mapExecutor());
    }

    /**
     * Lists what lies around a position from near to far, looking further only when more is asked for.
     *
     * @param finder lists what lies in an area
     * @param distance distance to the position in blocks
     * @param step radius looked through first, doubled each time
     * @param seed world seed
     * @param probe terrain and climate source
     * @param x world X of the position
     * @param z world Z of the position
     * @param limit search radius in blocks
     * @param <T> what is listed
     * @return each one within the radius once
     */
    public static <T> Stream<T> nearestFirst(Finder<T> finder, ToDoubleFunction<T> distance, int step, long seed,
            TerrainProbe probe, int x, int z, int limit) {
        return IntStream.iterate(step, radius -> radius < 2 * limit, radius -> 2 * radius)
                .map(radius -> Math.min(radius, limit)).boxed()
                .flatMap(r -> finder.near(seed, probe, x - r, z - r, x + r, z + r).stream()
                        .filter(found -> distance.applyAsDouble(found) <= r)
                        .sorted(Comparator.comparingDouble(distance)))
                .distinct();
    }

    /**
     * Picks a trail point of one deposit on the calling thread, away from every deposit if possible.
     *
     * @param seed world seed
     * @param source the deposit
     * @param probe terrain and climate source
     * @param seaLevel Y of the sea surface
     * @param pick random number that selects one of the suitable points
     * @return the point, empty if its trail has none
     */
    private Optional<Plume.Spot> spot(long seed, S source, TerrainProbe probe, int seaLevel, int pick) {
        PlumePath<S> path = path(seed, source, probe, seaLevel);
        List<S> around = sourcesAround(seed, probe, path);
        return Arrays.stream(SPOT_DISTANCES)
                .mapToObj(distance -> Plume.mapSpots(path, around, distance, probe, seaLevel, params))
                .filter(spots -> !spots.isEmpty()).findFirst()
                .map(spots -> spots.get(Math.floorMod(pick, spots.size())));
    }

    /**
     * Picks a trail point of one deposit even if it lies under water.
     *
     * @param seed world seed
     * @param source the deposit
     * @param probe terrain and climate source
     * @param seaLevel Y of the sea surface
     * @param pick random number that selects one of the suitable points
     * @return a point rich in grains, or the end of the trail if there is none
     */
    private Plume.Spot spotAtSea(long seed, S source, TerrainProbe probe, int seaLevel, int pick) {
        PlumePath<S> path = path(seed, source, probe, seaLevel);
        List<Plume.Spot> spots = Plume.mapSpots(path, List.of(source), SPOT_DISTANCES[SPOT_DISTANCES.length - 1],
                probe, Integer.MIN_VALUE + 1, params);
        int end = path.xs().length - 1;
        return spots.isEmpty() ? new Plume.Spot(path.xs()[end], path.zs()[end])
                : spots.get(Math.floorMod(pick, spots.size()));
    }

    /**
     * Collects the trails that can reach an area on the calling thread.
     *
     * @param seed world seed
     * @param probe terrain and climate source
     * @param seaLevel Y of the sea surface
     * @param minX west edge of the area in blocks
     * @param minZ north edge of the area in blocks
     * @param maxX east edge of the area in blocks
     * @param maxZ south edge of the area in blocks
     * @return the trails of all deposits close enough to the area
     */
    private List<PlumePath<S>> collect(long seed, TerrainProbe probe, int seaLevel, int minX, int minZ, int maxX,
            int maxZ) {
        int reach = (int) Math.ceil(params.maxLength() * Plume.maxFactor(params));
        return finder.near(seed, probe, minX - reach, minZ - reach, maxX + reach, maxZ + reach).parallelStream()
                .filter(source -> distanceToArea(source, minX, minZ, maxX, maxZ)
                        <= params.maxLength() * factor(source, probe) + 2.0 * source.outcrop())
                .map(source -> path(seed, source, probe, seaLevel))
                .toList();
    }

    /**
     * Lists the deposits near a trail.
     *
     * @param seed world seed
     * @param probe terrain and climate source
     * @param path the trail
     * @return deposits within the search margin of the trail's bounding box
     */
    private List<S> sourcesAround(long seed, TerrainProbe probe, PlumePath<S> path) {
        return finder.near(seed, probe, minOf(path.xs()) - SPOT_SEARCH_MARGIN, minOf(path.zs()) - SPOT_SEARCH_MARGIN,
                maxOf(path.xs()) + SPOT_SEARCH_MARGIN, maxOf(path.zs()) + SPOT_SEARCH_MARGIN);
    }

    /**
     * Gives the trail of a deposit, tracing it on first use; threads asking meanwhile wait for that trace.
     *
     * @param seed world seed
     * @param source the deposit
     * @param probe terrain and climate source
     * @param seaLevel Y of the sea surface
     * @return the trail
     */
    private PlumePath<S> path(long seed, S source, TerrainProbe probe, int seaLevel) {
        CompletableFuture<PlumePath<S>> own = new CompletableFuture<>();
        CompletableFuture<PlumePath<S>> first = paths.get(source, key -> own);
        if (first == own) {
            try {
                own.complete(Plume.trace(source, source.heading().orElseGet(() -> Plume.fallbackAngle(seed, source,
                        areaSize)), probe, seaLevel, params));
            } catch (RuntimeException | Error failure) {
                own.completeExceptionally(failure);
                throw failure;
            }
        }
        return first.join();
    }

    /**
     * Gives the climate length factor of a deposit, measuring it on first use.
     *
     * @param source the deposit
     * @param probe terrain and climate source
     * @return the factor
     */
    private double factor(S source, TerrainProbe probe) {
        return factors.get(source, key -> Plume.lengthFactor(source, probe, params));
    }

    /**
     * Measures the distance from a deposit centre to a rectangle.
     *
     * @param source the deposit
     * @param minX west edge in blocks
     * @param minZ north edge in blocks
     * @param maxX east edge in blocks
     * @param maxZ south edge in blocks
     * @return distance in blocks, 0 inside
     */
    private static double distanceToArea(TrailSource source, int minX, int minZ, int maxX, int maxZ) {
        double dx = Math.max(0, Math.max(minX - source.x(), source.x() - maxX));
        double dz = Math.max(0, Math.max(minZ - source.z(), source.z() - maxZ));
        return Math.hypot(dx, dz);
    }

    /**
     * Gives the smallest coordinate of a path.
     *
     * @param values coordinates
     * @return the smallest, rounded toward zero
     */
    private static int minOf(double[] values) {
        return (int) Arrays.stream(values).min().orElseThrow();
    }

    /**
     * Gives the largest coordinate of a path.
     *
     * @param values coordinates
     * @return the largest, rounded toward zero
     */
    private static int maxOf(double[] values) {
        return (int) Arrays.stream(values).max().orElseThrow();
    }
}
