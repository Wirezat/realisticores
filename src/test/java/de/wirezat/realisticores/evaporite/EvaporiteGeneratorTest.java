package de.wirezat.realisticores.evaporite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;

class EvaporiteGeneratorTest {
    private static final long SEED = 42L;
    private static final int CELLS = 30;
    private static final EvaporiteParams PARAMS = EvaporiteParams.defaults();

    private static TerrainProbe flat(ResourceKey<Biome> biome) {
        return TestBiomes.probe(63, (x, z) -> 70, (x, z) -> biome);
    }

    private static int basins(TerrainProbe probe) {
        EvaporiteGenerator generator = new EvaporiteGenerator(PARAMS);
        int found = 0;
        for (int cellX = 0; cellX < CELLS; cellX++) {
            for (int cellZ = 0; cellZ < CELLS; cellZ++) {
                found += generator.basinInCell(SEED, probe, cellX, cellZ).isPresent() ? 1 : 0;
            }
        }
        return found;
    }

    @Test
    void basinOnlyWithDrySample() {
        assertEquals(0, basins(flat(Biomes.PLAINS)));
        int cell = PARAMS.cells().cellSize();
        double ninth = cell / 3.0;
        TerrainProbe corner = TestBiomes.probe(63, (x, z) -> 70, (x, z) -> Math.floorMod(x, cell) < ninth
                && Math.floorMod(z, cell) < ninth ? Biomes.DESERT : Biomes.PLAINS);
        EvaporiteGenerator generator = new EvaporiteGenerator(PARAMS);
        for (int cellX = 0; cellX < CELLS; cellX++) {
            for (int cellZ = 0; cellZ < CELLS; cellZ++) {
                Evaporite b = generator.basinInCell(SEED, corner, cellX, cellZ).orElseThrow();
                assertTrue(Math.floorMod(b.x(), cell) < ninth && Math.floorMod(b.z(), cell) < ninth, b.toString());
            }
        }
    }

    @Test
    void taggedOceanBiomeCounts() {
        assertEquals(CELLS * CELLS, basins(flat(Biomes.WARM_OCEAN)));
        assertEquals(0, basins(flat(Biomes.OCEAN)));
    }

    @Test
    void sameSeedSameBasins() {
        TerrainProbe probe = flat(Biomes.BADLANDS);
        EvaporiteGenerator first = new EvaporiteGenerator(PARAMS);
        EvaporiteGenerator second = new EvaporiteGenerator(PARAMS);
        for (int cell = -10; cell < 10; cell++) {
            assertEquals(first.basinInCell(SEED, probe, cell, 3), second.basinInCell(SEED, probe, cell, 3));
        }
    }

    @Test
    void axesWithinRange() {
        EvaporiteGenerator generator = new EvaporiteGenerator(PARAMS);
        TerrainProbe probe = flat(Biomes.DESERT);
        for (int cell = 0; cell < 200; cell++) {
            Evaporite b = generator.basinInCell(SEED, probe, cell, -cell).orElseThrow();
            double mean = Math.sqrt(b.longRadius() * b.shortRadius());
            assertTrue(mean >= 150 - 1e-9 && mean <= 300 + 1e-9, b.toString());
            assertTrue(b.shortRadius() / b.longRadius() >= 0.6 - 1e-9 && b.shortRadius() <= b.longRadius(),
                    b.toString());
        }
    }

    @Test
    void foldedNeedsOneHighRimPoint() {
        int[] inner = {70, 70, 70, 70, 70, 70, 70, 70, 70};
        EvaporiteParams.ReliefParams relief = PARAMS.relief();
        assertFalse(EvaporiteSite.of(inner, new int[] {70, 70, 70, 70, 70, 70, 70, 70}, relief).folded(relief));
        assertTrue(EvaporiteSite.of(inner, new int[] {100, 70, 70, 70, 70, 70, 70, 70}, relief).folded(relief));
        assertFalse(EvaporiteSite.of(inner, new int[] {99, 70, 99, 70, 70, 70, 70, 70}, relief).folded(relief));
    }

    @Test
    void noBasinInHighMountains() {
        EvaporiteParams.ReliefParams relief = PARAMS.relief();
        int[] rim = {70, 70, 70, 70, 70, 70, 70, 70};
        assertTrue(EvaporiteSite.of(new int[] {70, 70, 70, 70, 171, 70, 70, 70, 70}, rim, relief).mountain(relief));
        assertFalse(EvaporiteSite.of(new int[] {70, 70, 70, 70, 170, 70, 70, 70, 70}, rim, relief)
                .mountain(relief));
        TerrainProbe alps = TestBiomes.probe(63, (x, z) -> 70 + Math.floorMod(x, 300), (x, z) -> Biomes.DESERT);
        EvaporiteGenerator generator = new EvaporiteGenerator(PARAMS);
        Optional<Evaporite> none = generator.basinInCell(SEED, alps, 0, 0);
        assertTrue(none.isEmpty(), none.toString());
    }

    @Test
    void emeraldPointLiesInsideTheBasin() {
        EvaporiteParams folded = new EvaporiteParams(PARAMS.cells(), PARAMS.basin(),
                new EvaporiteParams.ReliefParams(0, 1, 100), PARAMS.layers(), PARAMS.fold(), PARAMS.domes(),
                PARAMS.emerald(), PARAMS.surface());
        EvaporiteGenerator generator = new EvaporiteGenerator(folded);
        TerrainProbe probe = flat(Biomes.DESERT);
        for (int cell = 0; cell < 300; cell++) {
            Evaporite b = generator.basinInCell(SEED, probe, cell, cell % 7).orElseThrow();
            assertTrue(b.folded() && !b.faults().isEmpty(), b.toString());
            BlockPos p = EvaporiteBasin.veinPoint(b);
            assertTrue(b.edge(p.getX(), p.getZ(), folded.basin()) < folded.basin().taperFrom(), b.toString());
        }
    }
}
