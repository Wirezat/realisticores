package de.wirezat.realisticores.bogiron;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.worldgen.Climate;
import de.wirezat.realisticores.worldgen.IntRange;
import java.util.Optional;
import java.util.function.Predicate;
import org.junit.jupiter.api.Test;

class BogFieldTest {
    private static final BogField FIELD = new BogField(BogIronParams.defaults());
    private static final long SEED = 7L;
    private static final int SEA = 63;
    private static final int SIDE = 200;

    private static Site land(int groundY) {
        return new Site(groundY, SEA, 0, Climate.TEMPERATE, false, false, false);
    }

    private static Site lake(int depth) {
        return new Site(SEA - depth, SEA, depth, Climate.TEMPERATE, false, false, false);
    }

    private static double share(Predicate<int[]> hit) {
        int hits = 0;
        for (int i = 0; i < SIDE * SIDE; i++) {
            if (hit.test(new int[] {(i % SIDE) * 97, (i / SIDE) * 89})) {
                hits++;
            }
        }
        return (double) hits / (SIDE * SIDE);
    }

    private static double crustShare(Site site) {
        return share(p -> FIELD.crust(SEED, p[0], p[1], site).isPresent());
    }

    private static double lakeShare(Site site) {
        return share(p -> FIELD.lakeBed(SEED, p[0], p[1], site));
    }

    @Test
    void dryClimateHasNoCrust() {
        assertEquals(0.0, crustShare(new Site(64, SEA, 0, Climate.DRY, false, false, false)));
    }

    @Test
    void crustOnlyUpToRiseAboveSea() {
        assertTrue(crustShare(land(SEA + 4)) > 0.0);
        assertEquals(0.0, crustShare(land(SEA + 5)));
    }

    @Test
    void wetBiomeReachesWetRise() {
        assertTrue(crustShare(new Site(SEA + 10, SEA, 0, Climate.TEMPERATE, true, false, false)) > 0.0);
        assertEquals(0.0, crustShare(new Site(SEA + 11, SEA, 0, Climate.TEMPERATE, true, false, false)));
    }

    @Test
    void crustLiesZeroToTwoBelowGroundAndIsOneOrTwoThick() {
        Site site = land(64);
        for (int i = 0; i < SIDE * SIDE; i++) {
            Optional<IntRange> crust = FIELD.crust(SEED, (i % SIDE) * 97, (i / SIDE) * 89, site);
            if (crust.isPresent()) {
                int depth = 64 - crust.get().max();
                int thick = crust.get().max() - crust.get().min() + 1;
                assertTrue(depth >= 0 && depth <= 2, "depth " + depth);
                assertTrue(thick >= 1 && thick <= 2, "thickness " + thick);
            }
        }
    }

    @Test
    void crustReachesTheSurfaceOnlyAtOutcrops() {
        int crust = 0;
        int outcrop = 0;
        for (int i = 0; i < SIDE * SIDE; i++) {
            Optional<IntRange> found = FIELD.crust(SEED, (i % SIDE) * 97, (i / SIDE) * 89, land(64));
            if (found.isPresent()) {
                crust++;
                outcrop += found.get().max() == 64 ? 1 : 0;
            }
        }
        assertEquals(0.10, (double) outcrop / crust, 0.04);
    }

    @Test
    void crustShareMatchesConfig() {
        assertEquals(0.10, crustShare(land(64)), 0.03);
    }

    @Test
    void marshWaterCountsAsLand() {
        Site marsh = new Site(SEA - 2, SEA, 2, Climate.TEMPERATE, true, true, false);
        assertTrue(FIELD.marsh(marsh));
        assertTrue(crustShare(marsh) > 0.0);
        assertEquals(0.0, lakeShare(marsh));
    }

    @Test
    void lakeBedNeedsShallowInlandWater() {
        assertTrue(lakeShare(lake(4)) > 0.0);
        assertEquals(0.0, lakeShare(lake(5)));
        assertEquals(0.0, lakeShare(lake(0)));
        assertEquals(0.0, lakeShare(new Site(SEA - 2, SEA, 2, Climate.OCEAN, false, false, false)));
        assertEquals(0.0, lakeShare(new Site(SEA - 2, SEA, 2, Climate.TEMPERATE, false, false, true)));
        assertFalse(FIELD.marsh(lake(2)));
    }

    @Test
    void shoreHasNoCrust() {
        assertEquals(0.0, crustShare(new Site(64, SEA, 0, Climate.TEMPERATE, false, false, true)));
    }

    @Test
    void lakeOreLiesWhereCrustWouldBe() {
        for (int i = 0; i < SIDE * SIDE; i++) {
            int x = (i % SIDE) * 97;
            int z = (i / SIDE) * 89;
            if (FIELD.crust(SEED, x, z, land(64)).isPresent()) {
                assertTrue(FIELD.lakeBed(SEED, x, z, lake(2)), x + " " + z);
            }
        }
    }

    @Test
    void riverWaterCarriesLakeOreNotCrust() {
        Site river = new Site(SEA - 2, SEA, 2, Climate.TEMPERATE, true, false, false);
        assertFalse(FIELD.marsh(river));
        assertEquals(0.0, crustShare(river));
        assertTrue(lakeShare(river) > 0.0);
    }

    @Test
    void lakeShareMatchesConfig() {
        assertEquals(0.15, lakeShare(lake(2)), 0.04);
    }

    @Test
    void unreachableColumnsHoldNoOreInAnyBiome() {
        BogIronParams.LowlandParams lowland = BogIronParams.defaults().lowland();
        int high = SEA + Math.max(lowland.rise(), lowland.wetRise()) + 1;
        assertTrue(FIELD.reachable(high - 1, SEA, 0));
        assertFalse(FIELD.reachable(high, SEA, 0));
        for (Climate climate : Climate.values()) {
            for (int flags = 0; flags < 8; flags++) {
                Site site = new Site(high, SEA, 0, climate, (flags & 1) != 0, (flags & 2) != 0, (flags & 4) != 0);
                assertEquals(0.0, crustShare(site));
                assertEquals(0.0, share(p -> FIELD.lakeBed(SEED, p[0], p[1], site)));
            }
        }
    }

    @Test
    void columnsOutsideThePatchNoiseHoldNoOreOnAnySite() {
        Site wetLand = new Site(SEA + 1, SEA, 0, Climate.TEMPERATE, true, true, false);
        assertEquals(0.0, share(p -> !FIELD.possible(SEED, p[0], p[1])
                && (FIELD.crust(SEED, p[0], p[1], land(SEA)).isPresent()
                        || FIELD.crust(SEED, p[0], p[1], wetLand).isPresent()
                        || FIELD.lakeBed(SEED, p[0], p[1], lake(2)))));
        assertTrue(share(p -> !FIELD.possible(SEED, p[0], p[1])) > 0.5);
    }
}
