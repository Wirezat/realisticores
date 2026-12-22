package de.wirezat.realisticores.impact;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class ImpactGeneratorTest {
    private static final long SEED = 11L;
    private static final ImpactGenerator GENERATOR = new ImpactGenerator(ImpactParams.defaults());

    @Test
    void oneCraterPerCell() {
        int cell = ImpactParams.defaults().small().cellSize();
        for (int cellX = -3; cellX <= 3; cellX++) {
            for (int cellZ = -3; cellZ <= 3; cellZ++) {
                int minX = cellX * cell;
                int minZ = cellZ * cell;
                long inCell = GENERATOR.near(SEED, minX + cell / 2, minZ + cell / 2, cell * 2).stream()
                        .filter(i -> i.size() == ImpactSize.SMALL)
                        .filter(i -> i.x() >= minX && i.x() < minX + cell && i.z() >= minZ && i.z() < minZ + cell)
                        .count();
                assertEquals(1, inCell, "cell " + cellX + "/" + cellZ);
            }
        }
    }

    @Test
    void densityMatchesTheSpec() {
        int half = 200_000;
        Map<ImpactSize, Integer> counts = new EnumMap<>(ImpactSize.class);
        for (Impact impact : GENERATOR.near(SEED, 0, 0, half)) {
            if (Math.abs(impact.x()) < half && Math.abs(impact.z()) < half) {
                counts.merge(impact.size(), 1, Integer::sum);
            }
        }
        double units = 400.0 * 400.0 / 100.0;
        assertEquals(5.0, counts.get(ImpactSize.SMALL) / units, 5.0 * 0.15);
        assertEquals(0.5, counts.get(ImpactSize.LARGE) / units, 0.5 * 0.15);
    }

    @Test
    void angleSharesFollowTheSpec() {
        List<Impact> impacts = GENERATOR.near(SEED, 0, 0, 320_000);
        Map<ImpactAngle, Integer> counts = new EnumMap<>(ImpactAngle.class);
        impacts.forEach(impact -> counts.merge(impact.angle(), 1, Integer::sum));
        assertEquals(0.50, counts.get(ImpactAngle.STEEP) / (double) impacts.size(), 0.02);
        assertEquals(0.43, counts.get(ImpactAngle.OBLIQUE) / (double) impacts.size(), 0.02);
        assertEquals(0.07, counts.get(ImpactAngle.GRAZING) / (double) impacts.size(), 0.02);
    }

    @Test
    void sameCraterFromEveryChunk() {
        Impact impact = GENERATOR.near(SEED, 0, 0, 20_000).get(0);
        List<Impact> fromWest = GENERATOR.near(SEED, impact.x() - 8, impact.z(), 64);
        List<Impact> fromEast = new ImpactGenerator(ImpactParams.defaults())
                .near(SEED, impact.x() + 8, impact.z(), 64);
        assertEquals(List.of(impact), fromWest.stream().filter(i -> i.x() == impact.x() && i.z() == impact.z())
                .toList());
        assertEquals(List.of(impact), fromEast.stream().filter(i -> i.x() == impact.x() && i.z() == impact.z())
                .toList());
    }
}
