package de.wirezat.realisticores.ophiolite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.Optional;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;

class MassifGeneratorTest {
    private static final long SEED = 42L;
    private static final int CELLS = 70;

    private static TerrainProbe flat(ResourceKey<Biome> biome) {
        return TestBiomes.probe(63, (x, z) -> 90, (x, z) -> biome);
    }

    private static double shareOfCellsWithMassif(ResourceKey<Biome> biome) {
        MassifGenerator generator = new MassifGenerator(OphioliteParams.defaults());
        TerrainProbe probe = flat(biome);
        int found = 0;
        for (int cellX = 0; cellX < CELLS; cellX++) {
            for (int cellZ = 0; cellZ < CELLS; cellZ++) {
                found += generator.massifInCell(SEED, probe, cellX, cellZ).isPresent() ? 1 : 0;
            }
        }
        return found / (double) (CELLS * CELLS);
    }

    @Test
    void tropicalCellsUseTropicalChance() {
        assertEquals(0.5, shareOfCellsWithMassif(Biomes.SAVANNA), 0.03);
        assertEquals(0.125, shareOfCellsWithMassif(Biomes.PLAINS), 0.02);
    }

    @Test
    void noMassifUnderOcean() {
        assertEquals(0.0, shareOfCellsWithMassif(Biomes.OCEAN));
    }

    @Test
    void sameSeedSameMassifs() {
        TerrainProbe probe = flat(Biomes.JUNGLE);
        MassifGenerator first = new MassifGenerator(OphioliteParams.defaults());
        MassifGenerator second = new MassifGenerator(OphioliteParams.defaults());
        for (int cell = -20; cell < 20; cell++) {
            assertEquals(first.massifInCell(SEED, probe, cell, 3), second.massifInCell(SEED, probe, cell, 3));
        }
    }

    @Test
    void footprintWithinDiameterAndElongation() {
        MassifGenerator generator = new MassifGenerator(OphioliteParams.defaults());
        TerrainProbe probe = flat(Biomes.SAVANNA);
        int seen = 0;
        for (int cellX = 0; cellX < 40; cellX++) {
            for (int cellZ = 0; cellZ < 40; cellZ++) {
                Optional<Massif> found = generator.massifInCell(SEED, probe, cellX, cellZ);
                if (found.isEmpty()) {
                    continue;
                }
                Massif m = found.get();
                seen++;
                assertTrue(m.halfLong() >= 30 && m.halfLong() <= 118.6, m.toString());
                assertTrue(m.halfShort() >= 19.0 && m.halfShort() <= 75, m.toString());
                assertTrue(m.halfLong() >= m.halfShort() && m.halfLong() / m.halfShort() <= 2.5 + 1e-9, m.toString());
                assertTrue(m.depth() >= 30 && m.depth() <= 60, m.toString());
            }
        }
        assertTrue(seen > 500, "massifs seen: " + seen);
    }

    @Test
    void nearestIsTheClosestCentre() {
        MassifGenerator generator = new MassifGenerator(OphioliteParams.defaults());
        TerrainProbe probe = flat(Biomes.PLAINS);
        int cell = OphioliteParams.defaults().cells().cellSize();
        double expected = Double.MAX_VALUE;
        for (int cellX = -12; cellX <= 12; cellX++) {
            for (int cellZ = -12; cellZ <= 12; cellZ++) {
                Optional<Massif> m = generator.massifInCell(SEED, probe, cellX, cellZ);
                if (m.isPresent()) {
                    expected = Math.min(expected, Math.hypot(m.get().x() - 700, m.get().z() + 300));
                }
            }
        }
        Massif nearest = generator.nearest(SEED, probe, 700, -300, 8 * cell).orElseThrow();
        assertEquals(expected, Math.hypot(nearest.x() - 700, nearest.z() + 300), 1e-9);
    }

    @Test
    void oneTropicalSampleMakesATropicalCellWithItsMassifThere() {
        int cell = OphioliteParams.defaults().cells().cellSize();
        TerrainProbe probe = TestBiomes.probe(63, (x, z) -> 90, (x, z) -> Math.floorMod(x, cell) < cell / 3
                && Math.floorMod(z, cell) < cell / 3 ? Biomes.SAVANNA : Biomes.PLAINS);
        MassifGenerator generator = new MassifGenerator(OphioliteParams.defaults());
        int found = 0;
        for (int cellX = 0; cellX < CELLS; cellX++) {
            for (int cellZ = 0; cellZ < CELLS; cellZ++) {
                Optional<Massif> m = generator.massifInCell(SEED, probe, cellX, cellZ);
                if (m.isPresent()) {
                    found++;
                    boolean inTropics = Math.floorMod(m.get().x(), cell) < cell / 3
                            && Math.floorMod(m.get().z(), cell) < cell / 3;
                    assertTrue(inTropics, m.get().toString());
                }
            }
        }
        assertEquals(0.5, found / (double) (CELLS * CELLS), 0.03);
    }
}
