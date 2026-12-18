package de.wirezat.realisticores.saltpan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import de.wirezat.realisticores.worldgen.ValueNoise;
import java.util.List;
import java.util.function.BiFunction;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;

class PanAreaTest {
    private static final long SEED = 9L;
    private static final int SEA = 63;
    private static final SaltPanParams PARAMS = SaltPanParams.defaults();
    private static final int GRID = PARAMS.grid();

    private static TerrainProbe desert(BiFunction<Integer, Integer, Integer> height) {
        return TestBiomes.probe(SEA, height, (x, z) -> Biomes.DESERT);
    }

    private static double shareOfPanPoints(TerrainProbe probe) {
        PanArea area = new PanArea(PARAMS);
        int found = 0;
        int all = 0;
        for (int gx = 0; gx < 800; gx += GRID) {
            for (int gz = 0; gz < 800; gz += GRID) {
                all++;
                found += area.pan(SEED, probe, gx, gz) ? 1 : 0;
            }
        }
        return found / (double) all;
    }

    private static int panPoint(TerrainProbe probe) {
        PanArea area = new PanArea(PARAMS);
        for (int gx = 0; ; gx += GRID) {
            if (area.pan(SEED, probe, gx, 0)) {
                return gx;
            }
        }
    }

    @Test
    void flatDryLowlandIsPanInPatches() {
        TerrainProbe probe = desert((x, z) -> SEA + 2);
        PanArea area = new PanArea(PARAMS);
        int found = 0;
        int all = 0;
        for (int x = 0; x < 800; x += 3) {
            for (int z = 0; z < 800; z += 7) {
                all++;
                found += area.factor(SEED, probe, x, z) > 0.0 ? 1 : 0;
            }
        }
        assertEquals(0.5, found / (double) all, 0.08);
    }

    @Test
    void crustOutlineDoesNotFollowTheGrid() {
        TerrainProbe probe = desert((x, z) -> SEA + 2);
        SaltPanCarver carver = new SaltPanCarver(PARAMS, new PanArea(PARAMS), List.of());
        int edges = 0;
        int onGrid = 0;
        for (int z = 0; z < 400; z += 5) {
            boolean last = false;
            for (int x = 0; x < 400; x++) {
                boolean crust = carver.field().crust(SEED, x, z, carver.column(SEED, probe, x, z, SEA + 2, false))
                        .isPresent();
                if (x > 0 && crust != last) {
                    edges++;
                    onGrid += Math.floorMod(x, GRID) == 0 ? 1 : 0;
                }
                last = crust;
            }
        }
        assertTrue(edges > 100, "edges " + edges);
        assertTrue(onGrid < edges / 5, onGrid + " of " + edges + " edges on the grid");
    }

    @Test
    void tooHighOrUnderWaterHasNone() {
        assertTrue(shareOfPanPoints(desert((x, z) -> SEA + 5)) > 0.4);
        assertEquals(0.0, shareOfPanPoints(desert((x, z) -> SEA + 6)));
        assertEquals(0.0, shareOfPanPoints(desert((x, z) -> SEA - 2)));
        assertEquals(0.0, shareOfPanPoints(TestBiomes.probe(SEA, (x, z) -> SEA + 2, (x, z) -> Biomes.PLAINS)));
    }

    @Test
    void flatnessComparesSixteenBlocksAway() {
        int gx = panPoint(desert((x, z) -> SEA + 2));
        TerrainProbe step = desert((x, z) -> SEA + 2 + (x > gx + 12 ? 3 : 0));
        assertFalse(new PanArea(PARAMS).pan(SEED, step, gx, 0));
        TerrainProbe near = desert((x, z) -> SEA + 2 + (x > gx + 12 && x < gx + 15 ? 3 : 0));
        assertTrue(new PanArea(PARAMS).pan(SEED, near, gx, 0));
    }

    @Test
    void panIsLevelOverBumps() {
        TerrainProbe probe = desert((x, z) -> Math.floorMod(x, GRID) == 0 && Math.floorMod(z, GRID) == 0 ? SEA + 2
                : SEA + 2 + Math.floorMod(x * 7 + z * 3, 4));
        PanArea area = new PanArea(PARAMS);
        int full = 0;
        for (int x = 0; x < 400; x++) {
            for (int z = 0; z < 400; z += 5) {
                if (area.factor(SEED, probe, x, z) >= 1.0) {
                    full++;
                    assertEquals(SEA + 2, area.level(SEED, probe, x, z), 1e-9, x + " " + z);
                }
            }
        }
        assertTrue(full > 100, "full " + full);
    }

    @Test
    void edgeWithoutStep() {
        TerrainProbe probe = desert((x, z) -> x < 160 ? SEA + 2 : SEA + 2 + (x - 160) / 4);
        SaltPanCarver carver = new SaltPanCarver(PARAMS, new PanArea(PARAMS), List.of());
        for (int z = 0; z < 160; z += 7) {
            int last = Integer.MIN_VALUE;
            for (int x = 0; x < 320; x++) {
                int ground = probe.terrainHeight(x, z);
                PanColumn column = carver.column(SEED, probe, x, z, ground, false);
                int top = column.factor() > 0.0 ? carver.field().top(column) : ground;
                if (last != Integer.MIN_VALUE) {
                    assertTrue(Math.abs(top - last) <= 1, x + " " + z + ": " + last + " -> " + top);
                }
                last = top;
            }
        }
    }

    @Test
    void ruleIsChunkIndependent() {
        TerrainProbe probe = desert((x, z) -> SEA + 2 + Math.floorMod(x / 5 + z / 7, 3)
                + (x > 200 ? (x - 200) / 3 : 0));
        PanArea forward = new PanArea(PARAMS);
        PanArea backward = new PanArea(PARAMS);
        double[] factors = new double[300];
        double[] levels = new double[300];
        for (int x = 0; x < 300; x++) {
            factors[x] = forward.factor(SEED, probe, x, 5);
            levels[x] = factors[x] > 0 ? forward.level(SEED, probe, x, 5) : 0;
        }
        for (int x = 299; x >= 0; x--) {
            assertEquals(factors[x], backward.factor(SEED, probe, x, 5), "x " + x);
            if (factors[x] > 0) {
                assertEquals(levels[x], backward.level(SEED, probe, x, 5), "x " + x);
            }
        }
    }

    @Test
    void levelStepsAtMostOneOnRollingLowland() {
        TerrainProbe probe = desert((x, z) -> SEA + 1 + (int) (2.5 + 2.5 * ValueNoise.sample2(5L, x, z, 60.0)));
        SaltPanCarver carver = new SaltPanCarver(PARAMS, new PanArea(PARAMS), List.of());
        int steps = 0;
        int pairs = 0;
        for (int z = 0; z < 400; z += 3) {
            Integer last = null;
            for (int x = 0; x < 400; x++) {
                int ground = probe.terrainHeight(x, z);
                PanColumn column = carver.column(SEED, probe, x, z, ground, false);
                Integer top = column.factor() > 0.0 ? carver.field().top(column) : null;
                if (last != null && top != null) {
                    pairs++;
                    steps += top.equals(last) ? 0 : 1;
                    assertTrue(Math.abs(top - last) <= 1, x + " " + z + ": " + last + " -> " + top);
                }
                last = top;
            }
        }
        assertTrue(pairs > 1000 && steps < pairs / 10, steps + " steps of " + pairs);
    }

    @Test
    void chunkFactorsMatchColumnFactors() {
        TerrainProbe probe = TestBiomes.probe(SEA, (x, z) -> SEA + 1 + (int) (2 * Math.sin(x / 23.0)),
                (x, z) -> x < 300 ? Biomes.DESERT : Biomes.FOREST);
        PanArea area = new PanArea(PARAMS);
        int inside = 0;
        for (int cx = -8; cx < 30; cx++) {
            ChunkPos chunk = new ChunkPos(cx, cx % 5 - 2);
            double[] factors = area.factors(SEED, probe, chunk);
            for (int i = 0; i < 256; i++) {
                int x = chunk.getMinBlockX() + i / 16;
                int z = chunk.getMinBlockZ() + i % 16;
                assertEquals(area.factor(SEED, probe, x, z), factors[i], x + " " + z);
                inside += factors[i] > 0.0 ? 1 : 0;
            }
        }
        assertTrue(inside > 0);
    }
}
