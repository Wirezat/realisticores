package de.wirezat.realisticores.saltpan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class SaltPanFieldTest {
    private static final long SEED = 9L;
    private static final int LEVEL = 65;
    private static final SaltPanParams PARAMS = SaltPanParams.defaults();
    private static final SaltPanField FIELD = new SaltPanField(PARAMS);

    private static PanColumn pan(int ground, double factor, boolean coast) {
        return new PanColumn(ground, false, true, factor, LEVEL, coast);
    }

    @Test
    void crustOnlyInsideThePan() {
        for (int x = 0; x < 200; x++) {
            assertTrue(FIELD.crust(SEED, x, 0, pan(LEVEL, 1.0, false)).isPresent());
            assertTrue(FIELD.crust(SEED, x, 0, pan(LEVEL, 0.1, false)).isEmpty());
            assertTrue(FIELD.crust(SEED, x, 0, pan(LEVEL, 0.0, false)).isEmpty());
        }
    }

    @Test
    void crustEdgeIsRagged() {
        int crust = 0;
        for (int x = 0; x < 400; x++) {
            crust += FIELD.crust(SEED, x, 3, pan(LEVEL, 0.4, false)).isPresent() ? 1 : 0;
        }
        assertTrue(crust > 50 && crust < 350, "crust " + crust);
    }

    @Test
    void waterHasNone() {
        assertTrue(FIELD.crust(SEED, 0, 0, new PanColumn(LEVEL, true, true, 1.0, LEVEL, false)).isEmpty());
    }

    @Test
    void notDryHasNone() {
        assertTrue(FIELD.crust(SEED, 0, 0, new PanColumn(LEVEL, false, false, 1.0, LEVEL, false)).isEmpty());
    }

    @Test
    void panLiesLevel() {
        for (int ground : new int[] {LEVEL - 1, LEVEL, LEVEL + 3, LEVEL + 9}) {
            assertEquals(LEVEL, FIELD.top(pan(ground, 1.0, false)), "ground " + ground);
        }
    }

    @Test
    void edgeRisesToTheGround() {
        assertEquals(LEVEL + 5, FIELD.top(pan(LEVEL + 10, 0.5, false)));
        assertEquals(LEVEL + 9, FIELD.top(pan(LEVEL + 10, 0.1, false)));
        assertEquals(LEVEL, FIELD.top(pan(LEVEL - 1, 0.5, false)));
    }

    @Test
    void coastIsSabkhaWithoutLithium() {
        assertFalse(FIELD.crust(SEED, 0, 0, pan(LEVEL, 1.0, true)).orElseThrow().inland());
        assertTrue(FIELD.crust(SEED, 0, 0, pan(LEVEL, 1.0, false)).orElseThrow().inland());
    }

    @Test
    void inlandHasLithiumAndNitratine() {
        for (String ore : new String[] {"lithium_crust", "nitratine_crust"}) {
            int hit = 0;
            int all = 0;
            for (int x = 0; x < 600; x++) {
                for (int z = 0; z < 600; z += 2) {
                    all++;
                    hit += FIELD.patch(SEED, ore, x, z, 0.03) ? 1 : 0;
                }
            }
            assertEquals(0.03, hit / (double) all, 0.01, ore);
        }
    }

    @Test
    void gypsumUnderTheCrust() {
        for (int x = 0; x < 300; x++) {
            Optional<SaltPanField.Crust> crust = FIELD.crust(SEED, x, 7, pan(LEVEL, 1.0, false));
            assertTrue(crust.orElseThrow().gypsum() >= 1 && crust.get().gypsum() <= 2, crust.toString());
        }
    }
}
