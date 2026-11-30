package de.wirezat.realisticores.ore;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class LookTest {
    @Test
    void wayPicksInEqualParts() {
        Look gold = new Look(true, List.of("angular", "rounded", "flaky"));
        assertEquals("angular", gold.atWay(0.0, 300.0));
        assertEquals("angular", gold.atWay(99.0, 300.0));
        assertEquals("rounded", gold.atWay(100.0, 300.0));
        assertEquals("flaky", gold.atWay(200.0, 300.0));
        assertEquals("flaky", gold.atWay(900.0, 300.0));
        Look cassiterite = new Look(true, List.of("angular", "rounded"));
        assertEquals("angular", cassiterite.atWay(249.0, 500.0));
        assertEquals("rounded", cassiterite.atWay(250.0, 500.0));
        assertEquals("rounded", cassiterite.atWay(2000.0, 500.0));
    }

    @Test
    void gradePicksPaleBarrenPoorRich() {
        Look pyrope = new Look(false, List.of("pale", "brown", "plain", "violet"));
        assertEquals("pale", pyrope.atGrade(1.0, 49));
        assertEquals("brown", pyrope.atGrade(0.0, 50));
        assertEquals("plain", pyrope.atGrade(0.15, 50));
        assertEquals("violet", pyrope.atGrade(1.0, 50));
    }
}
