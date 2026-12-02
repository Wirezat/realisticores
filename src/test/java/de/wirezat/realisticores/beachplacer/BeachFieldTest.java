package de.wirezat.realisticores.beachplacer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.IntBinaryOperator;
import org.junit.jupiter.api.Test;

class BeachFieldTest {
    private static final BeachPlacerParams PARAMS = BeachPlacerParams.defaults();
    private static final BeachField FIELD = new BeachField(PARAMS);
    private static final long SEED = 7L;
    private static final IntBinaryOperator SEA_WEST = (x, z) -> x < 0 ? CoastGrid.OCEAN
            : x < 20 ? CoastGrid.BEACH : CoastGrid.OTHER;

    private static int[] spot(double d, boolean inProvince, boolean inLens) {
        for (int i = 0; i < 200_000; i++) {
            int x = (i % 400) * 37;
            int z = (i / 400) * 41;
            if (FIELD.province(SEED, x, z) == inProvince && (FIELD.lens(SEED, x, z, d) > 0.0) == inLens) {
                return new int[] {x, z};
            }
        }
        throw new AssertionError("no spot");
    }

    private static int[] layers(int[] p, double ocean, double beach, int rise) {
        return FIELD.layers(SEED, p[0], p[1], new CoastGrid.Coast(ocean, beach), rise);
    }

    @Test
    void coastColumnInProvinceAndLensHasLayers() {
        assertTrue(layers(spot(4, true, true), 4, 0, 2).length > 0);
    }

    @Test
    void noLayersOutsideLensOrProvince() {
        assertEquals(0, layers(spot(4, true, false), 4, 0, 2).length);
        assertEquals(0, layers(spot(4, false, true), 4, 0, 2).length);
    }

    @Test
    void noLayersWithoutBeachBiomeNearby() {
        assertEquals(0, layers(spot(20, true, true), 20, PARAMS.coast().beachReach() + 1, 2).length);
    }

    @Test
    void duneLayersStartOneToThreeBelowSurface() {
        int checked = 0;
        for (int i = 0; i < 200_000 && checked < 100; i++) {
            int[] p = {(i % 400) * 37, (i / 400) * 41};
            if (FIELD.province(SEED, p[0], p[1]) && FIELD.lens(SEED, p[0], p[1], 24) > 0.0) {
                int first = layers(p, 24, 8, 5)[0];
                assertTrue(first >= 1 && first <= 3, "first " + first);
                checked++;
            }
        }
        assertEquals(100, checked);
    }

    @Test
    void swashLayerLiesOpenOnlyAtWaterHeight() {
        int[] p = spot(3, true, true);
        assertEquals(0, layers(p, 3, 0, PARAMS.openRise())[0]);
        assertEquals(1, layers(p, 3, 0, PARAMS.openRise() + 1)[0]);
    }

    @Test
    void coastIsChunkIndependent() {
        CoastGrid west = new CoastGrid(PARAMS.coast());
        CoastGrid east = new CoastGrid(PARAMS.coast());
        for (int z = 0; z < 16; z++) {
            for (int x = -16; x < 0; x++) {
                west.at(SEED, SEA_WEST, x, z);
            }
        }
        for (int z = 0; z < 16; z++) {
            assertEquals(east.at(SEED, SEA_WEST, 15, z), west.at(SEED, SEA_WEST, 15, z));
            assertEquals(east.at(SEED, SEA_WEST, 16, z), west.at(SEED, SEA_WEST, 16, z));
        }
    }

    @Test
    void coastDistanceGrowsInland() {
        CoastGrid grid = new CoastGrid(PARAMS.coast());
        assertEquals(0.0, grid.at(SEED, SEA_WEST, -8, 0).ocean());
        assertEquals(16.0, grid.at(SEED, SEA_WEST, 12, 0).ocean(), 1e-9);
        assertEquals(0.0, grid.at(SEED, SEA_WEST, 12, 0).beach());
        assertEquals(14.0, grid.at(SEED, SEA_WEST, 30, 0).beach(), 1e-9);
    }
}
