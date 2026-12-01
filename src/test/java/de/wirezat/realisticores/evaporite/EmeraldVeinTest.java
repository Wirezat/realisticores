package de.wirezat.realisticores.evaporite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.worldgen.Fault;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

class EmeraldVeinTest {
    private static final EvaporiteShape SHAPE = new EvaporiteShape(EvaporiteParams.defaults());
    private static final List<Fault> FAULT = List.of(new Fault(1.0, 0.0, 0.0, 0.0));
    private static final int SURFACE = 70;

    private static int veinWidth(Evaporite b, int z) {
        EvaporiteShape.Layers layers = SHAPE.layers(b, 0, z).orElseThrow();
        int y = layers.top() + 1;
        int width = 0;
        for (int x = -8; x <= 8; x++) {
            width += SHAPE.zone(b, x, y, z, SURFACE, true).filter(Zone.EMERALD_VEIN::equals).isPresent() ? 1 : 0;
        }
        return width;
    }

    @Test
    void veinsOnlyInFoldedBasins() {
        Evaporite flat = EvaporiteShapeTest.basin(false, List.of(), FAULT);
        for (int x = -3; x <= 3; x++) {
            assertEquals(0, EvaporiteShapeTest.count(EvaporiteShapeTest.zones(flat, x, 0, SURFACE, true),
                    Zone.EMERALD_VEIN));
        }
    }

    @Test
    void veinRunsInTheBlackShale() {
        Evaporite b = EvaporiteShapeTest.basin(true, List.of(), FAULT);
        for (int z = -60; z <= 60; z += 6) {
            EvaporiteShape.Layers layers = SHAPE.layers(b, 0, z).orElseThrow();
            for (int x = -4; x <= 4; x++) {
                for (int y = -64; y <= SURFACE; y++) {
                    if (SHAPE.zone(b, x, y, z, SURFACE, true).filter(Zone.EMERALD_VEIN::equals).isPresent()) {
                        EvaporiteShape.Layers here = SHAPE.layers(b, x, z).orElseThrow();
                        assertTrue(y > here.top() && y <= here.shaleTop(), x + " " + y + " " + z);
                    }
                }
            }
            int width = veinWidth(b, z);
            assertTrue(width >= 1 && width <= 2, "width " + width + " at " + z + " " + layers);
        }
    }

    @Test
    void haloBesideTheVein() {
        Evaporite b = EvaporiteShapeTest.basin(true, List.of(), FAULT);
        int y = SHAPE.layers(b, 0, 0).orElseThrow().top() + 1;
        int first = Integer.MAX_VALUE;
        int last = Integer.MIN_VALUE;
        for (int x = -8; x <= 8; x++) {
            if (SHAPE.zone(b, x, y, 0, SURFACE, true).filter(Zone.EMERALD_VEIN::equals).isPresent()) {
                first = Math.min(first, x);
                last = Math.max(last, x);
            }
        }
        assertEquals(Zone.VEIN_HALO, SHAPE.zone(b, first - 1, y, 0, SURFACE, true).orElseThrow());
        assertEquals(Zone.VEIN_HALO, SHAPE.zone(b, last + 1, y, 0, SURFACE, true).orElseThrow());
        assertEquals(Zone.BLACK_SHALE, SHAPE.zone(b, last + 3, y, 0, SURFACE, true).orElseThrow());
    }

    @Test
    void veinFraysOut() {
        Evaporite b = EvaporiteShapeTest.basin(true, List.of(), FAULT);
        Set<Integer> widths = new HashSet<>();
        for (int z = -100; z <= 100; z += 3) {
            widths.add(veinWidth(b, z));
        }
        assertEquals(Set.of(1, 2), widths);
    }
}
