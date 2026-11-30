package de.wirezat.realisticores.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class VeinBodyTest {
    private static final long SEED = 77L;
    private static final int SAMPLES = 20000;

    @Test
    void swellAveragesOne() {
        double sum = 0.0;
        for (int i = 0; i < SAMPLES; i++) {
            double swell = VeinBody.swell(SEED, i * 7.3, i * 3.1 % 300);
            assertTrue(swell >= 0.0 && swell <= 3.0);
            sum += swell;
        }
        assertEquals(1.0, sum / SAMPLES, 0.05);
    }

    @Test
    void thinsToNothingAtTheBottom() {
        for (int along = -40; along <= 40; along++) {
            assertEquals(0.0, VeinBody.taper(SEED, along, -36 - VeinBody.FRAY, 80, -36, Double.POSITIVE_INFINITY));
            assertEquals(1.0, VeinBody.taper(SEED, along, -36 + 25 + VeinBody.FRAY, 80, -36,
                    Double.POSITIVE_INFINITY));
        }
    }

    @Test
    void thinsToNothingAtTheEnds() {
        for (int y = -10; y <= 80; y++) {
            assertEquals(0.0, VeinBody.taper(SEED, 80 + VeinBody.FRAY, y, 80, -40, Double.POSITIVE_INFINITY));
            assertEquals(0.0, VeinBody.taper(SEED, -80 - VeinBody.FRAY, y, 80, -40, Double.POSITIVE_INFINITY));
        }
    }

    @Test
    void blindVeinsThinUpward() {
        for (int along = -40; along <= 40; along++) {
            assertEquals(0.0, VeinBody.taper(SEED, along, 70 + VeinBody.FRAY, 80, -40, 70));
            assertTrue(VeinBody.taper(SEED, along, 70 - 10 - VeinBody.FRAY, 80, -40, 70) > 0.99);
        }
    }

    @Test
    void shootsCoverThirtyPercentAndAverageOne() {
        int rich = 0;
        double sum = 0.0;
        for (int i = 0; i < SAMPLES; i++) {
            double shoot = VeinBody.shoot(SEED, i * 7.3, i * 3.1 % 300);
            rich += shoot == VeinBody.RICH ? 1 : 0;
            sum += shoot;
        }
        assertEquals(0.3, (double) rich / SAMPLES, 0.03);
        assertEquals(1.0, sum / SAMPLES, 0.05);
        assertEquals(4.0 / 0.15, VeinBody.RICH / VeinBody.LEAN, 1e-9);
    }

    @Test
    void shootsAreSteep() {
        assertTrue(runLength(0, 1) > 2.0 * runLength(1, 0));
    }

    /**
     * Measures how long ore shoots run in one direction of the vein plane.
     *
     * @param stepAlong step along strike
     * @param stepDown step in Y
     * @return mean length of a rich run in steps
     */
    private static double runLength(int stepAlong, int stepDown) {
        int runs = 0;
        int rich = 0;
        boolean inside = false;
        for (int line = 0; line < 200; line++) {
            for (int i = 0; i < 400; i++) {
                double along = stepAlong * i + stepDown * line * 13.0;
                double y = stepDown * i + stepAlong * line * 13.0;
                boolean hit = VeinBody.shoot(SEED, along, y) == VeinBody.RICH;
                if (hit) {
                    rich++;
                    runs += inside ? 0 : 1;
                }
                inside = hit;
            }
            inside = false;
        }
        return (double) rich / runs;
    }
}
