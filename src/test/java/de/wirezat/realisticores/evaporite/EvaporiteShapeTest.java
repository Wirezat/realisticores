package de.wirezat.realisticores.evaporite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.worldgen.Fault;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class EvaporiteShapeTest {
    private static final EvaporiteParams PARAMS = EvaporiteParams.defaults();
    private static final EvaporiteShape SHAPE = new EvaporiteShape(PARAMS);
    private static final int SURFACE = 70;

    static Evaporite basin(boolean folded, List<SaltDome> domes, List<Fault> faults) {
        return new Evaporite(0, 0, 200, 150, 0.0, 7L, SURFACE, folded, domes, faults, folded ? 6 : 0, 160);
    }

    static List<Zone> zones(Evaporite b, int x, int z, int surface, boolean dry) {
        List<Zone> out = new ArrayList<>();
        for (int y = -64; y <= surface; y++) {
            out.add(SHAPE.zone(b, x, y, z, surface, dry).orElse(null));
        }
        return out;
    }

    static int count(List<Zone> zones, Zone zone) {
        return (int) zones.stream().filter(zone::equals).count();
    }

    private static int lowestDome(List<Zone> zones) {
        for (int i = 0; i < zones.size(); i++) {
            if (zones.get(i) != null && zones.get(i).domeSalt()) {
                return i - 64;
            }
        }
        return Integer.MIN_VALUE;
    }

    private static int highest(List<Zone> zones, Zone zone) {
        return zones.lastIndexOf(zone) - 64;
    }

    private static int sum(Evaporite b, int x, int z) {
        List<Zone> zones = zones(b, x, z, SURFACE, true);
        return count(zones, Zone.CARBONATE) + count(zones, Zone.SULFATE) + count(zones, Zone.SALT)
                + count(zones, Zone.POTASH);
    }

    @Test
    void layersInOrder() {
        List<Zone> zones = zones(basin(false, List.of(), List.of()), 0, 0, SURFACE, true);
        List<Zone> order = zones.stream().filter(z -> z != null).distinct().toList();
        assertEquals(List.of(Zone.CARBONATE, Zone.SULFATE, Zone.SALT, Zone.POTASH), order);
        assertTrue(count(zones, Zone.CARBONATE) >= 1 && count(zones, Zone.CARBONATE) <= 2, zones.toString());
        assertTrue(count(zones, Zone.SULFATE) >= 2 && count(zones, Zone.SULFATE) <= 4, zones.toString());
        assertTrue(count(zones, Zone.SALT) >= 6 && count(zones, Zone.SALT) <= 12, zones.toString());
        assertTrue(count(zones, Zone.POTASH) >= 1 && count(zones, Zone.POTASH) <= 2, zones.toString());
    }

    @Test
    void potashOnlyTowardsTheCentre() {
        Evaporite b = basin(false, List.of(), List.of());
        for (int x = -200; x <= 200; x += 7) {
            for (int z = -150; z <= 150; z += 7) {
                if (b.edge(x, z, PARAMS.basin()) > PARAMS.layers().potashReach()) {
                    assertEquals(0, count(zones(b, x, z, SURFACE, true), Zone.POTASH), x + " " + z);
                }
            }
        }
    }

    @Test
    void layersWedgeOutToTheRim() {
        Evaporite b = basin(false, List.of(), List.of());
        assertTrue(sum(b, 0, 135) < sum(b, 0, 75));
        assertEquals(0, sum(b, 0, 200));
    }

    @Test
    void topFollowsTheDatum() {
        Evaporite b = basin(false, List.of(), List.of());
        assertEquals(SHAPE.layers(b, 30, 20).orElseThrow(), SHAPE.layers(b, 30, 20).orElseThrow());
        assertEquals(highest(zones(b, 30, 20, 70, true), Zone.POTASH),
                highest(zones(b, 30, 20, 95, true), Zone.POTASH));
    }

    @Test
    void domeRisesFromTheSalt() {
        Evaporite b = basin(false, List.of(new SaltDome(0, 0, 20, 8, 5, false)), List.of());
        List<Zone> zones = zones(b, 0, 0, SURFACE, true);
        assertEquals(SHAPE.layers(b, 0, 0).orElseThrow().saltBottom() + 1, lowestDome(zones));
        assertEquals(SURFACE - 8, Math.max(highest(zones, Zone.DOME_SALT), highest(zones, Zone.DOME_POTASH)));
    }

    @Test
    void domeWidensUpwards() {
        Evaporite b = basin(false, List.of(new SaltDome(0, 0, 20, 8, 5, false)), List.of());
        int base = SHAPE.layers(b, 0, 0).orElseThrow().saltBottom() + 1;
        int head = SURFACE - 8;
        assertTrue(SHAPE.zone(b, 17, base + 1, 0, SURFACE, true).filter(Zone::domeSalt).isEmpty());
        assertTrue(SHAPE.zone(b, 17, head - 1, 0, SURFACE, true).filter(Zone::domeSalt).isPresent());
        assertTrue(SHAPE.zone(b, 17, head + 1, 0, SURFACE, true).isPresent());
    }

    @Test
    void capRockOrder() {
        Evaporite b = basin(false, List.of(new SaltDome(0, 0, 20, 8, 4, false)), List.of());
        int head = SURFACE - 8;
        List<Optional<Zone>> cap = List.of(SHAPE.zone(b, 0, head + 1, 0, SURFACE, true),
                SHAPE.zone(b, 0, head + 2, 0, SURFACE, true), SHAPE.zone(b, 0, head + 3, 0, SURFACE, true),
                SHAPE.zone(b, 0, head + 4, 0, SURFACE, true));
        assertEquals(List.of(Optional.of(Zone.CAP_ANHYDRITE), Optional.of(Zone.CAP_ANHYDRITE),
                Optional.of(Zone.CAP_GYPSUM), Optional.of(Zone.CAP_CALCITE)), cap);
        assertTrue(SHAPE.zone(b, 0, head + 5, 0, SURFACE, true).isEmpty());
    }

    @Test
    void glacierHasNoCap() {
        Evaporite b = basin(false, List.of(new SaltDome(0, 0, 20, 8, 5, true)), List.of());
        List<Zone> zones = zones(b, 0, 0, SURFACE, true);
        assertTrue(SHAPE.zone(b, 0, SURFACE, 0, SURFACE, true).filter(Zone::domeSalt).isPresent());
        assertEquals(0, count(zones, Zone.CAP_ANHYDRITE) + count(zones, Zone.CAP_GYPSUM)
                + count(zones, Zone.CAP_CALCITE));
    }

    @Test
    void domeOutcropsOnlyInDryBiomes() {
        Evaporite b = basin(false, List.of(new SaltDome(0, 0, 20, 8, 5, true)), List.of());
        List<Zone> zones = zones(b, 0, 0, SURFACE, false);
        assertEquals(SURFACE - 8, Math.max(highest(zones, Zone.DOME_SALT), highest(zones, Zone.DOME_POTASH)));
        assertFalse(SHAPE.zone(b, 0, SURFACE, 0, SURFACE, false).filter(Zone::domeSalt).isPresent());
    }

    @Test
    void foldedHasBlackShale() {
        int shale = count(zones(basin(true, List.of(), List.of()), 0, 0, SURFACE, true), Zone.BLACK_SHALE);
        assertTrue(shale >= 6 && shale <= 10, "black shale " + shale);
        assertEquals(0, count(zones(basin(false, List.of(), List.of()), 0, 0, SURFACE, true), Zone.BLACK_SHALE));
    }

    @Test
    void layersStayBelowLowGround() {
        Evaporite b = basin(true, List.of(), List.of());
        int surface = 50;
        List<Zone> zones = zones(b, 0, 0, surface, false);
        int shaleCover = PARAMS.basin().cover().min() - PARAMS.layers().blackShale().max();
        for (int y = surface - PARAMS.basin().cover().min() + 1; y <= surface; y++) {
            Zone zone = zones.get(y + 64);
            assertTrue(zone == null || y <= surface - shaleCover && zone == Zone.BLACK_SHALE, "y " + y + " " + zone);
        }
        assertTrue(count(zones, Zone.SALT) > 0);
    }

    @Test
    void capRockStaysBelowTheSurface() {
        Evaporite b = basin(false, List.of(new SaltDome(0, 0, 20, 6, 6, false)), List.of());
        List<Zone> zones = zones(b, 0, 0, SURFACE, true);
        assertEquals(null, zones.get(SURFACE + 64));
        assertTrue(count(zones, Zone.CAP_CALCITE) > 0);
    }
}
