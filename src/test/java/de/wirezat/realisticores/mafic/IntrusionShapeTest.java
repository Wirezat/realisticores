package de.wirezat.realisticores.mafic;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class IntrusionShapeTest {
    private static final Intrusion ROUND = new Intrusion(new Site(0, 0, 100.0, 1.0, 0.0, 7L), 25.0, 95.0);

    private static List<Zone> zonesUp(IntrusionShape shape, int x) {
        IntrusionShape.Column column = shape.column(ROUND, x, 0).orElseThrow();
        List<Zone> zones = new ArrayList<>();
        for (int y = (int) Math.ceil(column.floorY()); y < column.roofY(); y++) {
            Zone zone = shape.zone(ROUND, column, y);
            if (zones.isEmpty() || zones.getLast() != zone) {
                zones.add(zone);
            }
        }
        return zones;
    }

    @Test
    void layersFollowTheFloor() {
        IntrusionShape shape = new IntrusionShape(MaficParams.defaults());
        assertEquals(70.0, ROUND.bottom());
        assertEquals(List.of(Zone.SULFIDE, Zone.PERIDOTITE, Zone.CHROMITITE, Zone.PERIDOTITE, Zone.CHROMITITE,
                Zone.PERIDOTITE, Zone.NORITE, Zone.REEF, Zone.NORITE, Zone.GABBRO, Zone.MAGNETITITE, Zone.GABBRO,
                Zone.MAGNETITITE, Zone.GABBRO), zonesUp(shape, 0));
        assertEquals(Zone.SULFIDE, zonesUp(shape, 50).getFirst());
        assertTrue(shape.column(ROUND, 50, 0).orElseThrow().floorY() > shape.column(ROUND, 0, 0).orElseThrow().floorY()
                + 5.0);
    }

    @Test
    void neverWiderThan200() {
        IntrusionShape shape = new IntrusionShape(MaficParams.defaults());
        Intrusion oval = new Intrusion(new Site(0, 0, 100.0, 0.8, 0.7, 7L), 25.0, 95.0);
        for (int x = -130; x <= 130; x++) {
            for (int z = -130; z <= 130; z++) {
                if (Math.hypot(x, z) > 100.0) {
                    assertTrue(shape.column(ROUND, x, z).isEmpty(), x + " " + z);
                    assertTrue(shape.column(oval, x, z).isEmpty(), x + " " + z);
                } else if (Math.hypot(x, z) <= 80.0) {
                    assertTrue(shape.column(ROUND, x, z).isPresent(), x + " " + z);
                }
            }
        }
    }
}
