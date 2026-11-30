package de.wirezat.realisticores.ironformation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.worldgen.Fault;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class FormationShapeTest {
    private static final IronFormationParams PARAMS = IronFormationParams.defaults();
    private static final int GROUND = 80;
    private static final Set<Zone> IRON = EnumSet.of(Zone.CAP, Zone.TACONITE);

    private static Formation formation(int manganese, List<Fault> faults) {
        return new Formation(0, 0, 0.0, 1000, Math.toRadians(10.0), GROUND, 30, manganese, 10, 10, faults, 1L);
    }

    private static Zone zone(Formation formation, int x, int y, int z) {
        return FormationShape.zoneAt(formation, PARAMS, x, y, z, GROUND, 7L);
    }

    private static int ironTop(Formation formation, int x, int z) {
        for (int y = GROUND; y >= -64; y--) {
            if (IRON.contains(zone(formation, x, y, z))) {
                return y;
            }
        }
        return Integer.MIN_VALUE;
    }

    @Test
    void layerDipsAwayFromOutcrop() {
        Formation formation = formation(0, List.of());
        assertEquals(Zone.CAP, zone(formation, 0, 70, 0));
        assertEquals(Zone.TACONITE, zone(formation, 0, 17, 300));
    }

    @Test
    void capReachesOnly25BelowGround() {
        Formation formation = formation(0, List.of());
        assertEquals(Zone.CAP, zone(formation, 0, GROUND - 15, 20));
        assertEquals(Zone.TACONITE, zone(formation, 0, GROUND - 30, 20));
    }

    @Test
    void noManganeseWithoutLayer() {
        Formation formation = formation(0, List.of());
        for (int y = -64; y <= GROUND; y++) {
            Zone zone = zone(formation, 0, y, 100);
            assertFalse(zone == Zone.MANGANESE || zone == Zone.MANGANESE_CAP, "y " + y);
        }
    }

    @Test
    void faultShiftsTheLayer() {
        Formation formation = formation(0, List.of(new Fault(1.0, 0.0, 0.0, 10.0)));
        assertEquals(10, ironTop(formation, 50, 100) - ironTop(formation, -50, 100));
    }

    @Test
    void layerEndsBeyondItsLength() {
        Formation formation = formation(6, List.of());
        for (int y = -64; y <= GROUND; y++) {
            assertEquals(Zone.HOST, zone(formation, 600, y, 50));
        }
    }

    @Test
    void layerPinchesOutDownward() {
        Formation formation = formation(0, List.of());
        int full = ironThickness(formation, 0, 300);
        assertEquals(full, ironThickness(formation, 0, 380), 1);
        int thinned = ironThickness(formation, 0, 600);
        assertTrue(thinned > 0 && thinned < full - 1, "thickness " + thinned + " of " + full);
        for (int y = -64; y <= GROUND; y++) {
            assertEquals(Zone.HOST, zone(formation, 0, y, 850), "y " + y);
        }
    }

    @Test
    void undersideKeepsDippingWhileThinning() {
        Formation formation = formation(0, List.of());
        int previous = Integer.MAX_VALUE;
        for (int z = 450; z <= 700; z += 50) {
            int lowest = Integer.MAX_VALUE;
            for (int y = GROUND; y >= -64; y--) {
                if (zone(formation, 0, y, z) != Zone.HOST) {
                    lowest = y;
                }
            }
            assertTrue(lowest < previous, "z " + z + ": " + lowest + " not below " + previous);
            previous = lowest;
        }
    }

    @Test
    void pinchOutEdgeIsFrayed() {
        Formation formation = formation(0, List.of());
        int shallowest = Integer.MAX_VALUE;
        int deepest = Integer.MIN_VALUE;
        for (int x = -300; x <= 300; x += 10) {
            int edge = 0;
            for (int z = 600; z <= 1000; z += 2) {
                for (int y = -64; y <= 0; y++) {
                    if (zone(formation, x, y, z) != Zone.HOST) {
                        edge = z;
                        break;
                    }
                }
            }
            shallowest = Math.min(shallowest, edge);
            deepest = Math.max(deepest, edge);
        }
        assertTrue(deepest - shallowest > 10, "edge from " + shallowest + " to " + deepest);
    }

    private static int ironThickness(Formation formation, int x, int z) {
        int blocks = 0;
        for (int y = -64; y <= GROUND; y++) {
            if (IRON.contains(zone(formation, x, y, z))) {
                blocks++;
            }
        }
        return blocks;
    }
}
