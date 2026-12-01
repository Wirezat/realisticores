package de.wirezat.realisticores.laterite;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;

class PlateauTest {
    private static final long SEED = 3L;
    private static final LateriteParams PARAMS = LateriteParams.defaults();

    private static double factor(TerrainProbe probe, int x, int z) {
        return new Plateau(PARAMS.plateau()).factor(SEED, probe, x, z);
    }

    @Test
    void flatHighSavannaIsPlateau() {
        TerrainProbe probe = TestBiomes.probe(63, (x, z) -> 90, (x, z) -> Biomes.SAVANNA);
        assertEquals(1.0, factor(probe, 100, 100));
    }

    @Test
    void slopeIsNoPlateau() {
        TerrainProbe probe = TestBiomes.probe(63, (x, z) -> 90 + x / 2, (x, z) -> Biomes.SAVANNA);
        assertEquals(0.0, factor(probe, 100, 100));
    }

    @Test
    void belowMinRiseIsNoPlateau() {
        assertEquals(1.0, factor(TestBiomes.probe(63, (x, z) -> 76, (x, z) -> Biomes.SAVANNA), 0, 0));
        assertEquals(0.0, factor(TestBiomes.probe(63, (x, z) -> 75, (x, z) -> Biomes.SAVANNA), 0, 0));
    }

    @Test
    void forestIsNoPlateau() {
        assertEquals(0.0, factor(TestBiomes.probe(63, (x, z) -> 90, (x, z) -> Biomes.FOREST), 0, 0));
    }

    @Test
    void factorRisesOverTwelveBlocks() {
        TerrainProbe probe = TestBiomes.probe(63, (x, z) -> x < 0 ? 70 : 90, (x, z) -> Biomes.SAVANNA);
        assertEquals(0.0, factor(probe, 0, 0));
        assertEquals(1.0 / 3, factor(probe, 4, 0), 1e-9);
        assertEquals(2.0 / 3, factor(probe, 8, 0), 1e-9);
        assertEquals(5.0 / 6, factor(probe, 12, 0), 1e-9);
        assertEquals(1.0, factor(probe, 16, 0));
        assertEquals(1.0, factor(probe, 40, 0));
    }

    @Test
    void fieldIsChunkIndependent() {
        TerrainProbe probe = TestBiomes.probe(63, (x, z) -> 90 + (int) (8 * Math.sin(x / 40.0)),
                (x, z) -> Biomes.SAVANNA);
        Plateau first = new Plateau(PARAMS.plateau());
        Plateau second = new Plateau(PARAMS.plateau());
        for (int x = -40; x < 40; x++) {
            second.factor(SEED, probe, x + 16, 0);
        }
        for (int x = 0; x < 32; x++) {
            assertEquals(first.factor(SEED, probe, x, 5), second.factor(SEED, probe, x, 5));
        }
    }
}
