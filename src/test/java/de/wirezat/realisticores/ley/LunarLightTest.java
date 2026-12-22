package de.wirezat.realisticores.ley;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class LunarLightTest {
    @Test
    void lunarOreIsDarkByDay() {
        assertEquals(0, LunarLight.level(false, 0));
    }

    @Test
    void lunarOreGlowsAtNight() {
        assertEquals(7, LunarLight.level(true, 3));
    }

    @Test
    void fullMoonIsBrightest() {
        assertEquals(12, LunarLight.level(true, 0));
        for (int phase = 1; phase < 8; phase++) {
            assertTrue(LunarLight.level(true, phase) < LunarLight.level(true, 0));
        }
    }
}
