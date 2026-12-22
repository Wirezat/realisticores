package de.wirezat.realisticores.impact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

class ImpactShapeTest {
    private static final int GROUND = 70;

    private static Impact impact(ImpactSize size, ImpactAngle angle, int diameter) {
        return new Impact(0, 0, size, angle, 0.0, diameter, 7L);
    }

    private static boolean columnHas(Impact impact, int x, int z, Zone zone) {
        for (int y = GROUND - 80; y <= GROUND + 20; y++) {
            if (ImpactShape.zone(impact, x, y, z, GROUND).equals(Optional.of(zone))) {
                return true;
            }
        }
        return false;
    }

    @Test
    void steepCraterIsRound() {
        Impact impact = impact(ImpactSize.SMALL, ImpactAngle.STEEP, 24);
        for (double r : new double[] {6.0, 10.0, 14.0}) {
            int east = ImpactShape.floor(impact, (int) r, 0, GROUND);
            for (int i = 1; i < 8; i++) {
                double a = i * Math.PI / 4.0;
                int floor = ImpactShape.floor(impact, (int) Math.round(r * Math.cos(a)),
                        (int) Math.round(r * Math.sin(a)), GROUND);
                assertEquals(east, floor, 1.0, "radius " + r + " direction " + i);
            }
        }
    }

    @Test
    void obliqueRimIsHigherDownrange() {
        Impact impact = impact(ImpactSize.LARGE, ImpactAngle.OBLIQUE, 80);
        assertTrue(ImpactShape.floor(impact, 40, 0, GROUND) > ImpactShape.floor(impact, 0, 40, GROUND));
    }

    @Test
    void grazingCraterIsElongatedAlongFlight() {
        Impact impact = impact(ImpactSize.SMALL, ImpactAngle.GRAZING, 30);
        assertTrue(ImpactShape.floor(impact, 12, 0, GROUND) < GROUND);
        assertTrue(ImpactShape.floor(impact, 0, 12, GROUND) >= GROUND);
    }

    @Test
    void onlyLargeCratersHaveACentralPeak() {
        assertTrue(columnHas(impact(ImpactSize.LARGE, ImpactAngle.STEEP, 80), 0, 0, Zone.CENTRAL_PEAK));
        for (int x = -15; x <= 15; x++) {
            assertFalse(columnHas(impact(ImpactSize.SMALL, ImpactAngle.STEEP, 30), x, 0, Zone.CENTRAL_PEAK));
        }
    }

    @Test
    void meteoriteLiesUnderTheCentreWhenSteep() {
        Impact impact = impact(ImpactSize.LARGE, ImpactAngle.STEEP, 80);
        assertTrue(columnHas(impact, 0, 0, Zone.METEORITE));
        assertFalse(columnHas(impact, 20, 0, Zone.METEORITE));
    }

    @Test
    void meteoriteShiftsDownrangeWhenOblique() {
        Impact impact = impact(ImpactSize.LARGE, ImpactAngle.OBLIQUE, 80);
        assertFalse(columnHas(impact, 0, 0, Zone.METEORITE));
        assertTrue(columnHas(impact, 36, 0, Zone.METEORITE));
    }

    @Test
    void grazingSplintersFollowTheFurrow() {
        Impact impact = impact(ImpactSize.LARGE, ImpactAngle.GRAZING, 80);
        boolean inFurrow = false;
        for (int x = -400; x <= 60; x++) {
            for (int z = -10; z <= 10; z++) {
                if (columnHas(impact, x, z, Zone.METEORITE)) {
                    assertTrue(Math.abs(z) <= 1, x + "/" + z);
                    inFurrow |= x < -40;
                }
            }
        }
        assertTrue(inFurrow);
    }

    @Test
    void smallMeteoriteIsShallow() {
        for (ImpactAngle angle : ImpactAngle.values()) {
            Impact impact = impact(ImpactSize.SMALL, angle, 30);
            boolean found = false;
            for (int x = -150; x <= 30; x++) {
                for (int z = -3; z <= 3; z++) {
                    int floor = ImpactShape.floor(impact, x, z, GROUND);
                    for (int y = floor; y >= GROUND - 60; y--) {
                        if (ImpactShape.zone(impact, x, y, z, GROUND).equals(Optional.of(Zone.METEORITE))) {
                            assertTrue(floor - y <= 5, angle + " " + x + "/" + z + " top " + y + " floor " + floor);
                            found = true;
                            break;
                        }
                    }
                }
            }
            assertTrue(found, angle.name());
        }
    }
}
