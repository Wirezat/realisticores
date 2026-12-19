package de.wirezat.realisticores.laterite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class LateriteFieldTest {
    private static final long SEED = 5L;
    private static final int GROUND = 90;
    private static final LateriteField FIELD = new LateriteField(LateriteParams.defaults());

    private static Profile profile(int x, int z, double factor, boolean nickel) {
        return FIELD.profile(SEED, x, z, new Column(GROUND, false, factor, nickel)).orElseThrow();
    }

    @Test
    void profileThicknessesInRange() {
        for (int x = 0; x < 200; x++) {
            Profile p = profile(x * 7, x * 3, 1.0, false);
            int crustDepth = GROUND - p.crustTop();
            int ore = p.crustBottom() - 1 - p.oreBottom();
            int mottled = p.oreBottom() - p.mottledBottom();
            int saprolite = p.mottledBottom() - p.saproliteBottom();
            if (p.closed() && !p.bowal()) {
                int crust = p.crustTop() - p.crustBottom() + 1;
                assertTrue(crust >= 1 && crust <= 2, p.toString());
            }
            assertTrue(p.bowal() || crustDepth >= 1 && crustDepth <= 2, p.toString());
            assertTrue(ore >= 2 && ore <= 5, p.toString());
            assertTrue(mottled >= 2 && mottled <= 4, p.toString());
            assertTrue(saprolite >= 3 && saprolite <= 6, p.toString());
        }
    }

    private static double share(double factor, boolean nickel, java.util.function.Predicate<Profile> test) {
        int hits = 0;
        int n = 0;
        for (int x = 0; x < 2000; x += 3) {
            for (int z = 0; z < 2000; z += 37) {
                n++;
                hits += test.test(profile(x, z, factor, nickel)) ? 1 : 0;
            }
        }
        return hits / (double) n;
    }

    @Test
    void bauxiteLensesTowardsTheCentre() {
        assertEquals(0.1, share(1.0, false, Profile::lens), 0.02);
        assertTrue(share(0.3, false, Profile::lens) < 0.05);
        assertEquals(0.0, share(1.0, true, Profile::lens));
    }

    @Test
    void columnsOutsideTheLensNoiseHoldNoLensAtAnyFactor() {
        int skipped = 0;
        for (int x = 0; x < 300; x++) {
            for (int z = 0; z < 300; z += 7) {
                if (!FIELD.lensPossible(SEED, x * 5, z * 3)) {
                    skipped++;
                    assertFalse(profile(x * 5, z * 3, 1.0, false).lens());
                }
            }
        }
        assertTrue(skipped > 0);
    }

    @Test
    void closedCrustOnSixtyPercent() {
        assertEquals(0.6, share(1.0, false, Profile::closed), 0.03);
        for (int x = 0; x < 300; x++) {
            Profile p = profile(x * 5, x * 11, 1.0, false);
            if (!p.closed()) {
                assertEquals(p.crustTop() + 1, p.crustBottom(), p.toString());
                assertFalse(p.bowal(), p.toString());
            }
        }
    }

    @Test
    void nickelProfileOnlyOverMassif() {
        Profile nickel = profile(10, 10, 1.0, true);
        assertTrue(nickel.nickel());
        assertEquals(nickel.oreBottom(), nickel.mottledBottom());
        assertFalse(profile(10, 10, 1.0, false).nickel());
    }

    @Test
    void thinProfileAtTheEdge() {
        for (int x = 0; x < 100; x++) {
            Profile full = profile(x * 13, 0, 1.0, false);
            Profile thin = profile(x * 13, 0, 0.2, false);
            if (thin.closed() && !thin.bowal()) {
                assertTrue(thin.crustTop() >= thin.crustBottom(), thin.toString());
            }
            assertTrue(thin.saproliteBottom() > full.saproliteBottom(), thin + " / " + full);
        }
    }

    @Test
    void noProfileUnderWaterOrOffThePlateau() {
        assertTrue(FIELD.profile(SEED, 0, 0, new Column(GROUND, true, 1.0, false)).isEmpty());
        assertTrue(FIELD.profile(SEED, 0, 0, new Column(GROUND, false, 0.0, false)).isEmpty());
    }

    @Test
    void boundariesAreWavy() {
        Set<Integer> bottoms = new HashSet<>();
        for (int x = 0; x < 64; x++) {
            Optional<Profile> p = FIELD.profile(SEED, x * 4, 0, new Column(GROUND, false, 1.0, false));
            bottoms.add(p.orElseThrow().oreBottom());
        }
        assertTrue(bottoms.size() >= 3, bottoms.toString());
    }
}
