package de.wirezat.realisticores.ophiolite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import java.util.Optional;
import net.minecraft.world.level.block.Block;
import org.junit.jupiter.api.Test;

class MassifShapeTest {
    private static final long SEED = 7L;
    private static final int SURFACE = 90;
    private static final MassifShape SHAPE = new MassifShape(OphioliteParams.defaults());
    private static final Massif ROUND = new Massif(0, 0, 60, 60, 0.0, 50);

    private static boolean serpentinite(Optional<Block> rock) {
        return rock.orElseThrow().equals(ModBlocks.SERPENTINITE.get());
    }

    @Test
    void rimAndTopAreSerpentinite() {
        int rim = 0;
        int rimTotal = 0;
        int top = 0;
        int topTotal = 0;
        int core = 0;
        int coreTotal = 0;
        for (int x = -60; x <= 60; x += 2) {
            for (int z = -60; z <= 60; z += 2) {
                double edge = SHAPE.edge(ROUND, SEED, x, z);
                for (int y = SURFACE - 30; y <= SURFACE; y += 3) {
                    Optional<Block> rock = SHAPE.rock(ROUND, SEED, x, y, z, SURFACE);
                    if (rock.isEmpty()) {
                        continue;
                    }
                    int depth = SURFACE - y;
                    if (edge > 0.76) {
                        rimTotal++;
                        rim += serpentinite(rock) ? 1 : 0;
                    } else if (depth < 6) {
                        topTotal++;
                        top += serpentinite(rock) ? 1 : 0;
                    } else if (edge < 0.5 && depth >= 10) {
                        coreTotal++;
                        core += serpentinite(rock) ? 1 : 0;
                    }
                }
            }
        }
        assertEquals(rimTotal, rim, "rim");
        assertEquals(topTotal, top, "top");
        double share = core / (double) coreTotal;
        assertTrue(share >= 0.05 && share <= 0.15, "serpentinite bands in the core: " + share);
    }

    @Test
    void lensThinsToTheEdge() {
        assertTrue(bottom(0) < bottom(0.9 * 60), "bottom in the middle " + bottom(0) + ", near the rim "
                + bottom(0.9 * 60));
    }

    private static int bottom(double x) {
        int y = SURFACE;
        while (SHAPE.rock(ROUND, SEED, (int) x, y - 1, 0, SURFACE).isPresent()) {
            y--;
        }
        return y;
    }

    @Test
    void edgeIsNotASmoothEllipse() {
        double min = Double.MAX_VALUE;
        double max = 0;
        for (int k = 0; k < 360; k++) {
            double a = Math.toRadians(k);
            double r = 0;
            while (SHAPE.edge(ROUND, SEED, r * Math.cos(a), r * Math.sin(a)) <= 1.0) {
                r += 0.25;
            }
            min = Math.min(min, r);
            max = Math.max(max, r);
        }
        assertTrue((max - min) / ((max + min) / 2) >= 0.1, "radius from " + min + " to " + max);
    }

    @Test
    void nothingOutsideTheFootprint() {
        assertTrue(SHAPE.rock(ROUND, SEED, 80, SURFACE - 5, 0, SURFACE).isEmpty());
        assertTrue(SHAPE.rock(ROUND, SEED, 0, SURFACE - 55, 0, SURFACE).isEmpty());
    }
}
