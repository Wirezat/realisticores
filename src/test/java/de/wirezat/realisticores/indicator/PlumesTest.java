package de.wirezat.realisticores.indicator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.worldgen.Climate;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.List;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;

class PlumesTest {
    private record Source(int x, int z, double outcrop) implements TrailSource {
    }

    private static final PlumeParams PARAMS = new PlumeParams(32.0, 320.0, 0.6, 0.05, 20.0, 0.08, 1.0, 1.0, 1.0,
            30.0, List.of(new PlumeParams.IndicatorParams("gold", 250.0, 0.3, Optional.empty())));
    private static final Source SOURCE = new Source(0, 0, 10.0);

    private static TerrainProbe slowAtFirst(AtomicInteger heights) {
        return new TerrainProbe() {
            @Override
            public int terrainHeight(int x, int z) {
                if (heights.getAndIncrement() == 0) {
                    try {
                        Thread.sleep(200);
                    } catch (InterruptedException interrupted) {
                        Thread.currentThread().interrupt();
                    }
                }
                return 100 - x / 10;
            }

            @Override
            public Climate climate(int x, int z) {
                return Climate.TEMPERATE;
            }

            @Override
            public boolean hasPrecipitation(int x, int y, int z) {
                return true;
            }

            @Override
            public int seaLevel() {
                return 63;
            }
        };
    }

    private static Plumes<Source> plumes() {
        return new Plumes<>(PARAMS, 1000, (seed, probe, minX, minZ, maxX, maxZ) -> List.of(SOURCE));
    }

    @Test
    void trailAskedForTwiceAtOnceIsTracedOnce() {
        AtomicInteger heights = new AtomicInteger();
        TerrainProbe probe = slowAtFirst(heights);
        plumes().reaching(1L, probe, 63, 0, 0, 15, 15).join();
        int once = heights.getAndSet(0);
        Plumes<Source> shared = plumes();
        CompletableFuture<List<PlumePath<Source>>> first = shared.reaching(1L, probe, 63, 0, 0, 15, 15);
        CompletableFuture<List<PlumePath<Source>>> second = shared.reaching(1L, probe, 63, 16, 0, 31, 15);
        first.join();
        second.join();
        assertEquals(once, heights.get());
    }

    @Test
    void mapLeadsToTheNearestDepositWithATrailOnLandElseToTheNearest() {
        TerrainProbe coast = TestBiomes.probe(63, (x, z) -> x < 2000 ? 40 : 100 + x / 100, (x, z) -> Biomes.PLAINS);
        List<Source> sources = List.of(new Source(9000, 0, 10.0), new Source(5000, 0, 10.0), SOURCE);
        Plumes<Source> plumes = new Plumes<>(PARAMS, 1000, (seed, probe, minX, minZ, maxX, maxZ) -> sources.stream()
                .filter(s -> s.x() >= minX && s.x() <= maxX && s.z() >= minZ && s.z() <= maxZ).toList());
        Plume.Spot spot = plumes.mapSpotNear(1L, coast, 63, 0, 0, 20000, 7).join().orElseThrow();
        assertTrue(Math.hypot(spot.x() - 5000, spot.z()) < 1000);
        Plume.Spot atSea = plumes.mapSpotNear(1L, coast, 63, 0, 0, 3000, 7).join().orElseThrow();
        assertTrue(Math.hypot(atSea.x(), atSea.z()) < 1000);
        assertTrue(plumes.mapSpotNear(1L, coast, 63, 0, 50000, 3000, 7).join().isEmpty());
    }
}
