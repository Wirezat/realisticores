package de.wirezat.realisticores.placer;

import com.mojang.logging.LogUtils;
import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.indicator.PlumePath;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import net.minecraft.world.level.ChunkPos;

/** Trails that may carry placers, gathered once per area and deposit kind so a chunk only checks boxes. */
public final class PlacerTrails {
    public static final PlacerTrails SHARED = new PlacerTrails();

    private static final int AREA = 512;
    private static final int CACHE_LIMIT = 1024;

    private volatile ConcurrentMap<Area, CompletableFuture<List<PlacerTrail>>> areas = new ConcurrentHashMap<>();

    /**
     * Lists the trails of one deposit kind that reach a rectangle.
     */
    @FunctionalInterface
    public interface Lookup {
        /**
         * Starts collecting the trails reaching a rectangle.
         *
         * @param minX west edge in blocks
         * @param minZ north edge in blocks
         * @param maxX east edge in blocks
         * @param maxZ south edge in blocks
         * @return future of the trails
         */
        CompletableFuture<List<? extends PlumePath<?>>> reaching(int minX, int minZ, int maxX, int maxZ);
    }

    /**
     * A deposit kind whose trails may carry placers.
     *
     * @param deposit deposit id
     * @param params trail settings of the kind
     * @param lookup lists its trails
     */
    public record Kind(String deposit, PlumeParams params, Lookup lookup) {
    }

    private record Area(long seed, String deposit, PlumeParams params, int x, int z) {
    }

    /**
     * Gives the trails whose box touches a chunk; the first chunk of an area starts the lookups of all kinds and
     * waits until its trails are traced.
     *
     * @param seed world seed
     * @param kinds deposit kinds that may carry placers
     * @param chunk the chunk
     * @return the trails touching the chunk; none for a kind whose trails could not be traced
     */
    public List<PlacerTrail> touching(long seed, List<Kind> kinds, ChunkPos chunk) {
        int x0 = chunk.getMinBlockX();
        int z0 = chunk.getMinBlockZ();
        int x1 = chunk.getMaxBlockX();
        int z1 = chunk.getMaxBlockZ();
        ConcurrentMap<Area, CompletableFuture<List<PlacerTrail>>> cache = areas;
        if (cache.size() >= CACHE_LIMIT) {
            cache.clear();
        }
        List<CompletableFuture<List<PlacerTrail>>> pending = new ArrayList<>();
        for (Kind kind : kinds) {
            Area area = new Area(seed, kind.deposit(), kind.params(), Math.floorDiv(x0, AREA),
                    Math.floorDiv(z0, AREA));
            pending.add(cache.computeIfAbsent(area, key -> trails(kind, key)));
        }
        List<PlacerTrail> found = new ArrayList<>();
        for (CompletableFuture<List<PlacerTrail>> trails : pending) {
            for (PlacerTrail trail : trails.join()) {
                if (trail.overlaps(x0, z0, x1, z1)) {
                    found.add(trail);
                }
            }
        }
        return found;
    }

    /** Forgets all areas, so chunks made after a config change use the new trails. */
    public void invalidate() {
        areas = new ConcurrentHashMap<>();
    }

    /**
     * Starts gathering the trails of one deposit kind reaching an area; a failed trace gives no trails.
     *
     * @param kind deposit kind
     * @param area the area
     * @return future of the trails with their boxes
     */
    private static CompletableFuture<List<PlacerTrail>> trails(Kind kind, Area area) {
        int minX = area.x() * AREA;
        int minZ = area.z() * AREA;
        return kind.lookup().reaching(minX, minZ, minX + AREA - 1, minZ + AREA - 1)
                .<List<PlacerTrail>>thenApply(paths -> paths.stream()
                        .<PlacerTrail>map(path -> PlacerTrail.of(kind.deposit(), path, area.params())).toList())
                .exceptionally(failure -> {
                    LogUtils.getLogger().error("Placer trails of {} near {},{} failed", kind.deposit(),
                            minX, minZ, failure);
                    return List.of();
                });
    }
}
