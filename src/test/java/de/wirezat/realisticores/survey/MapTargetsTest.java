package de.wirezat.realisticores.survey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.beachplacer.BeachPlacer;
import de.wirezat.realisticores.coal.BasinType;
import de.wirezat.realisticores.coal.Coal;
import de.wirezat.realisticores.coal.ResolvedBasin;
import de.wirezat.realisticores.evaporite.EvaporiteBasin;
import de.wirezat.realisticores.laterite.Laterite;
import de.wirezat.realisticores.saltpan.SaltPan;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.Comparator;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BiFunction;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;

class MapTargetsTest {
    private static final long SEED = 12345L;
    private static final int RADIUS = 40000;
    private static final TerrainProbe HILLS = TestBiomes.probe(63,
            (x, z) -> 90 + (int) (80.0 * Math.sin(x / 320.0) * Math.sin(z / 4000.0)), (x, z) -> Biomes.PLAINS);

    private static ResolvedBasin nearestOfAnyType(TerrainProbe probe, int x, int z) {
        return Stream.of(BasinType.values()).flatMap(type -> Coal.nearest(SEED, probe, type, x, z, RADIUS).stream())
                .min(Comparator.comparingDouble(b -> Math.hypot(b.basin().x() - x, b.basin().z() - z)))
                .orElseThrow();
    }

    @Test
    void rimPointLiesAtTheEdgeOfTheNearestBasinOfAnyType() {
        for (int x = -30000; x <= 30000; x += 6000) {
            BlockPos rim = Coal.nearestRim(SEED, HILLS, x, 2 * x, RADIUS, RandomSource.create(x)).orElseThrow();
            double edge = nearestOfAnyType(HILLS, x, 2 * x).basin().edgeDistance(rim.getX(), rim.getZ(),
                    Coal.params().basin());
            assertTrue(edge >= 0.9 && edge <= 1.0, "edge " + edge);
        }
    }

    @Test
    void rimPointAvoidsWaterUnlessTheWholeRimIsWet() {
        TerrainProbe dry = TestBiomes.probe(63, (x, z) -> 70, (x, z) -> Biomes.PLAINS);
        int shore = nearestOfAnyType(dry, 0, 0).basin().x();
        TerrainProbe halfWet = TestBiomes.probe(63, (x, z) -> x < shore ? 61 : 70, (x, z) -> Biomes.PLAINS);
        TerrainProbe wet = TestBiomes.probe(63, (x, z) -> 40, (x, z) -> Biomes.OCEAN);
        for (int i = 0; i < 20; i++) {
            assertTrue(Coal.nearestRim(SEED, halfWet, 0, 0, RADIUS, RandomSource.create(i)).orElseThrow()
                    .getX() >= shore);
        }
        assertTrue(Coal.nearestRim(SEED, wet, 0, 0, RADIUS, RandomSource.create(1)).isPresent());
    }

    @Test
    void saltDomeSearchExists() {
        assertNotNull(MapTargets.search(EvaporiteBasin.INSTANCE, "salt_dome"));
    }

    @Test
    void coarseSearchesHitARealFindWithFewLookups() {
        AtomicInteger lookups = new AtomicInteger();
        BiFunction<Integer, Integer, ResourceKey<Biome>> biomes = (x, z) -> {
            lookups.incrementAndGet();
            return z < 3000 ? Biomes.PLAINS : z < 3032 ? Biomes.BEACH : z < 4000 ? Biomes.OCEAN
                    : z < 6000 ? Biomes.SAVANNA : Biomes.DESERT;
        };
        TerrainProbe probe = TestBiomes.probe(63, (x, z) -> z >= 4000 && z < 6000 ? 90 : 65, biomes);
        BlockPos beach = BeachPlacer.nearby(SEED, probe, BlockPos.ZERO, RADIUS).orElseThrow();
        BlockPos laterite = Laterite.nearby(SEED, probe, BlockPos.ZERO, RADIUS).orElseThrow();
        BlockPos pan = SaltPan.nearby(SEED, probe, BlockPos.ZERO, RADIUS).orElseThrow();
        assertTrue(lookups.get() < 30000, "lookups " + lookups.get());
        assertEquals(beach, MapTargets.search(BeachPlacer.INSTANCE, "beach_placer").nearest(SEED, probe, beach, 0)
                .orElseThrow());
        assertEquals(laterite, MapTargets.search(Laterite.INSTANCE, "laterite").nearest(SEED, probe, laterite, 0)
                .orElseThrow());
        assertTrue(MapTargets.search(SaltPan.INSTANCE, "salt_pan").nearest(SEED, probe, pan, 0).isPresent());
    }
}
