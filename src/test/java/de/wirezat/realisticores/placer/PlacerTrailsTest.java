package de.wirezat.realisticores.placer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.indicator.PlumePath;
import de.wirezat.realisticores.indicator.TrailSource;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.level.ChunkPos;
import org.junit.jupiter.api.Test;

class PlacerTrailsTest {
    private record Source(int x, int z, double outcrop) implements TrailSource {
    }

    private static final PlumeParams PARAMS = new PlumeParams(8.0, 2000.0, 0.8, 0.02, 20.0, 0.05, 0.5, 0.5, 0.3,
            12.0, List.of(new PlumeParams.IndicatorParams("gold", 250.0, 0.3, Optional.empty())));
    private static final PlumePath<Source> PATH = new PlumePath<>(new Source(0, 0, 10.0),
            new double[] {0.0, 100.0, 200.0}, new double[] {0.0, 0.0, 0.0}, new double[] {0.0, 100.0, 200.0}, 1.0);

    private static PlacerTrails.Kind kind(AtomicInteger lookups) {
        return new PlacerTrails.Kind("porphyry_copper", PARAMS, (minX, minZ, maxX, maxZ) -> {
            lookups.incrementAndGet();
            return CompletableFuture.completedFuture(List.of(PATH));
        });
    }

    @Test
    void chunkOutsideEveryBoxGetsNoTrail() {
        PlacerTrails trails = new PlacerTrails();
        assertTrue(trails.touching(1L, List.of(kind(new AtomicInteger())), new ChunkPos(312, 312)).isEmpty());
    }

    @Test
    void chunkOnTheTrailGetsIt() {
        PlacerTrails trails = new PlacerTrails();
        List<PlacerTrail> found = trails.touching(1L, List.of(kind(new AtomicInteger())), new ChunkPos(6, 0));
        assertEquals(1, found.size());
        double density = found.get(0).density("gold", 100, 0);
        assertTrue(density > 0.0 && density <= 1.0, Double.toString(density));
    }

    @Test
    void invalidateDropsCachedArea() {
        PlacerTrails trails = new PlacerTrails();
        AtomicInteger lookups = new AtomicInteger();
        List<PlacerTrails.Kind> kinds = List.of(kind(lookups));
        trails.touching(1L, kinds, new ChunkPos(6, 0));
        trails.touching(1L, kinds, new ChunkPos(7, 0));
        assertEquals(1, lookups.get());
        trails.invalidate();
        trails.touching(1L, kinds, new ChunkPos(6, 0));
        assertEquals(2, lookups.get());
    }

    @Test
    void lookupsOfAllKindsStartBeforeTheFirstIsAwaited() {
        CompletableFuture<List<? extends PlumePath<?>>> first = new CompletableFuture<>();
        PlacerTrails.Kind waiting = new PlacerTrails.Kind("porphyry_copper", PARAMS,
                (minX, minZ, maxX, maxZ) -> first);
        PlacerTrails.Kind releasing = new PlacerTrails.Kind("kimberlite_pipe", PARAMS, (minX, minZ, maxX, maxZ) -> {
            first.complete(List.of(PATH));
            return CompletableFuture.completedFuture(List.of(PATH));
        });
        List<PlacerTrail> found = assertTimeoutPreemptively(Duration.ofSeconds(5),
                () -> new PlacerTrails().touching(1L, List.of(waiting, releasing), new ChunkPos(6, 0)));
        assertEquals(2, found.size());
    }

    @Test
    void failedLookupGivesNoTrail() {
        PlacerTrails.Kind broken = new PlacerTrails.Kind("porphyry_copper", PARAMS,
                (minX, minZ, maxX, maxZ) -> CompletableFuture.failedFuture(new IllegalStateException("trace")));
        assertTrue(new PlacerTrails().touching(1L, List.of(broken), new ChunkPos(6, 0)).isEmpty());
    }

    @Test
    void downstreamFollowsNearestSegment() {
        PlumePath<Source> bend = new PlumePath<>(new Source(0, 0, 10.0), new double[] {0.0, 100.0, 100.0},
                new double[] {0.0, 0.0, 100.0}, new double[] {0.0, 100.0, 200.0}, 1.0);
        PlacerTrail trail = PlacerTrail.of("porphyry_copper", bend, PARAMS);
        assertArrayEquals(new double[] {1.0, 0.0}, trail.downstream(40, 5), 1e-9);
        assertArrayEquals(new double[] {0.0, 1.0}, trail.downstream(105, 60), 1e-9);
    }
}
