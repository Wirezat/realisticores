package de.wirezat.realisticores.impact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.indicator.Plume;
import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.indicator.PlumePath;
import de.wirezat.realisticores.indicator.Plumes;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.List;
import java.util.Set;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;

class ImpactIndicatorsTest {
    @Test
    void dustDriftsDownrange() {
        TerrainProbe uphill = TestBiomes.probe(63, (x, z) -> 100 + x / 2, (x, z) -> Biomes.PLAINS);
        PlumeParams params = ImpactParams.defaults().plume();
        for (int i = 0; i < 4; i++) {
            double azimuth = i * Math.PI / 2.0;
            Impact impact = new Impact(0, 0, ImpactSize.LARGE, ImpactAngle.OBLIQUE, azimuth, 80, 3L);
            List<PlumePath<Impact>> paths = new Plumes<Impact>(params, 1000,
                    (seed, probe, minX, minZ, maxX, maxZ) -> List.of(impact))
                    .reaching(1L, uphill, 63, -200, -200, 200, 200).join();
            assertEquals(1, paths.size());
            double dx = Math.cos(azimuth) * 160;
            double dz = Math.sin(azimuth) * 160;
            assertTrue(Plume.density(paths.get(0), dx, dz, params, params.lead()) > 0.0, "azimuth " + i);
            assertTrue(Plume.density(paths.get(0), -dx, -dz, params, params.lead()) < 1e-6, "azimuth " + i);
        }
    }

    @Test
    void withoutMythicOnlyMeteoricIronShows() {
        OreConfig.Resolved without = TestOres.resolved(ImpactCrater.ID, mod -> false, Set.of());
        assertTrue(without.indicatorsOff(ImpactCrater.ID).contains("starrite"));
        assertFalse(without.indicatorsOff(ImpactCrater.ID).contains("meteoric_iron"));
    }
}
