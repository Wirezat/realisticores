package de.wirezat.realisticores.greisen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.worldgen.VeinBody;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class GreisenShapeTest {
    private static final long SEED = 11L;
    private static final GreisenShape SHAPE = new GreisenShape(GreisenParams.defaults());
    private static final GreisenShape.Vein VEIN = new GreisenShape.Vein(0, 0, 1, 0, 40, 2, 40, 0.0, 7L);

    private static Dome dome(boolean skarn) {
        return new Dome(0, 0, 80, 100, 60, 35, 12, Stage.SLIGHT, skarn, 0.3, 1.0, 42L);
    }

    private static Optional<Zone> zone(Dome dome, int x, int y, int z) {
        return SHAPE.zoneAt(dome, SEED, x, y, z);
    }

    private static Map<Zone, Integer> count(Dome dome, int minY, int maxY) {
        Map<Zone, Integer> counts = new EnumMap<>(Zone.class);
        for (int x = -150; x <= 150; x += 2) {
            for (int z = -150; z <= 150; z += 2) {
                for (int y = minY; y <= maxY; y += 2) {
                    zone(dome, x, y, z).ifPresent(found -> counts.merge(found, 1, Integer::sum));
                }
            }
        }
        return counts;
    }

    @Test
    void domeCoreIsGranite() {
        assertEquals(Optional.of(Zone.GRANITE), zone(dome(false), 0, 20, 0));
    }

    @Test
    void capSitsUnderRoof() {
        Dome dome = dome(false);
        assertEquals(Optional.of(Zone.GREISEN), zone(dome, 0, 59, 0));
        assertEquals(Optional.of(Zone.GRANITE), zone(dome, 0, 60 - 12 - 1, 0));
        assertTrue(zone(dome, 0, 61, 0).filter(found -> found != Zone.VEIN).isEmpty());
    }

    @Test
    void veinsRiseAboveCap() {
        Dome dome = dome(false);
        assertTrue(count(dome, 61, 130).getOrDefault(Zone.VEIN, 0) > 0);
        assertEquals(0, count(dome, 126, 140).getOrDefault(Zone.VEIN, 0));
    }

    @Test
    void skarnOnlyOnMarkedDomes() {
        Map<Zone, Integer> plain = count(dome(false), -40, 60);
        assertEquals(0, plain.getOrDefault(Zone.SKARN, 0) + plain.getOrDefault(Zone.MARBLE, 0));
        Map<Zone, Integer> marked = count(dome(true), -40, 60);
        assertTrue(marked.getOrDefault(Zone.SKARN, 0) > 0);
        assertTrue(marked.getOrDefault(Zone.MARBLE, 0) > 0);
    }

    @Test
    void bottomNotBelowFrayedBase() {
        assertTrue(zone(dome(false), 0, -40 - GreisenShape.FRAY - 1, 0).isEmpty());
    }

    @Test
    void graniteReachesBelowZero() {
        assertEquals(Optional.of(Zone.GRANITE), zone(dome(false), 0, -20, 0));
    }

    @Test
    void veinsStandOnTheDome() {
        Dome dome = dome(false);
        int veins = 0;
        for (int x = -150; x <= 150; x += 2) {
            for (int z = -150; z <= 150; z += 2) {
                double r = Math.hypot(x, z);
                for (int y = -40; y <= 130; y += 2) {
                    if (zone(dome, x, y, z).filter(found -> found == Zone.VEIN).isPresent()) {
                        veins++;
                        double above = y - GreisenShape.top(dome, r);
                        assertTrue(r < dome.radius() && above > 0 && above <= 60 + VeinBody.FRAY,
                                x + " " + y + " " + z);
                    }
                }
            }
        }
        assertTrue(veins > 0);
    }

    @Test
    void veinsThinOutAlongStrike() {
        GreisenShape.Column column = SHAPE.column(dome(false), SEED, 0, 0);
        int t = (int) Math.floor(column.top());
        assertEquals(1.0, GreisenShape.thinning(VEIN, column, 0, t + 20));
        double sum = 0.0;
        for (int y = t + 5; y <= t + 30; y++) {
            assertEquals(0.0, GreisenShape.thinning(VEIN, column, 40 + VeinBody.FRAY + 1, y));
            sum += GreisenShape.thinning(VEIN, column, 40, y);
        }
        double mean = sum / 26;
        assertTrue(mean > 0.0 && mean <= 0.34, Double.toString(mean));
    }

    @Test
    void veinsThinOutUpward() {
        GreisenShape.Column column = SHAPE.column(dome(false), SEED, 0, 0);
        int t = (int) Math.floor(column.top());
        double sum = 0.0;
        for (int along = -20; along <= 20; along++) {
            assertEquals(0.0, GreisenShape.thinning(VEIN, column, along, t + 40 + (int) VeinBody.FRAY + 1));
            sum += GreisenShape.thinning(VEIN, column, along, t + 40);
        }
        double mean = sum / 41;
        assertTrue(mean > 0.0 && mean <= 0.51, Double.toString(mean));
    }

    @Test
    void veinsThinOutBeforeTheDomeRim() {
        GreisenShape.Column inside = SHAPE.column(dome(false), SEED, 55, 0);
        GreisenShape.Column rim = SHAPE.column(dome(false), SEED, 79, 0);
        assertEquals(1.0, GreisenShape.thinning(VEIN, inside, 0, (int) Math.floor(inside.top()) + 5));
        assertTrue(GreisenShape.thinning(VEIN, rim, 0, (int) Math.floor(rim.top()) + 5) <= 1.0 / 15.0);
    }

    @Test
    void lensIsHalfSkarnHalfMarble() {
        Map<Zone, Integer> marked = count(dome(true), -40, 60);
        double ratio = marked.getOrDefault(Zone.SKARN, 0) / (double) marked.getOrDefault(Zone.MARBLE, 1);
        assertTrue(ratio > 0.7 && ratio < 1.3, Double.toString(ratio));
    }

    @Test
    void shapeIsOrderIndependent() {
        GreisenShape first = new GreisenShape(GreisenParams.defaults());
        GreisenShape second = new GreisenShape(GreisenParams.defaults());
        Dome dome = dome(true);
        for (int i = 0; i < 2000; i++) {
            int x = (i * 37) % 300 - 150;
            int y = (i * 53) % 170 - 40;
            int z = (i * 71) % 300 - 150;
            int j = 1999 - i;
            int x2 = (j * 37) % 300 - 150;
            int y2 = (j * 53) % 170 - 40;
            int z2 = (j * 71) % 300 - 150;
            second.zoneAt(dome, SEED, x2, y2, z2);
            assertEquals(first.zoneAt(dome, SEED, x, y, z), second.zoneAt(dome, SEED, x, y, z));
        }
    }
}
