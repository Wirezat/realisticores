package de.wirezat.realisticores.mafic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.worldgen.CratonMask;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;

class IntrusionGeneratorTest {
    private static final long SEED = 42L;
    private static final int CELLS = 40;
    private static final CratonMask EVERYWHERE = new CratonMask(4000.0, -2.0);

    private static TerrainProbe noHeights(ResourceKey<Biome> biome) {
        return TestBiomes.probe(63, (x, z) -> {
            throw new AssertionError("height read at " + x + " " + z);
        }, (x, z) -> biome);
    }

    private static int sites(IntrusionGenerator generator, TerrainProbe probe) {
        int found = 0;
        for (int cellX = 0; cellX < CELLS; cellX++) {
            for (int cellZ = 0; cellZ < CELLS; cellZ++) {
                found += generator.siteAt(SEED, probe, cellX, cellZ).isPresent() ? 1 : 0;
            }
        }
        return found;
    }

    @Test
    void noSiteOffCraton() {
        TerrainProbe probe = TestBiomes.probe(63, (x, z) -> 70, (x, z) -> Biomes.PLAINS);
        assertEquals(0, sites(new IntrusionGenerator(MaficParams.defaults(), new CratonMask(4000.0, 2.0)), probe));
        assertTrue(sites(new IntrusionGenerator(MaficParams.defaults(), EVERYWHERE), probe) >= 700);
    }

    @Test
    void rejectedSitesAndLocateNeverReadHeights() {
        IntrusionGenerator generator = new IntrusionGenerator(MaficParams.defaults(), EVERYWHERE);
        assertTrue(sites(generator, noHeights(Biomes.PLAINS)) >= 700);
        assertTrue(generator.nearest(SEED, noHeights(Biomes.PLAINS), 0, 0, 20000).isPresent());
        assertTrue(new IntrusionGenerator(MaficParams.defaults(), EVERYWHERE)
                .nearest(SEED, noHeights(Biomes.OCEAN), 0, 0, 20000).isEmpty());
    }

    @Test
    void rimSitsOnTheMedianHeight() {
        IntrusionGenerator generator = new IntrusionGenerator(MaficParams.defaults(), EVERYWHERE);
        Site site = generator.nearest(SEED, noHeights(Biomes.PLAINS), 0, 0, 20000).orElseThrow();
        AtomicInteger reads = new AtomicInteger();
        TerrainProbe probe = TestBiomes.probe(63, (x, z) -> {
            reads.incrementAndGet();
            return x == site.x() && z == site.z() ? 200 : 70;
        }, (x, z) -> Biomes.PLAINS);
        Intrusion intrusion = generator.intrusion(site, probe);
        assertEquals(site.radius() * 0.25, intrusion.depth(), 1e-9);
        assertEquals(70 - 4 + 0.1 * intrusion.depth(), intrusion.rim(), 1e-9);
        assertEquals(9, reads.get());
        generator.intrusion(site, probe);
        assertEquals(9, reads.get());
    }
}
