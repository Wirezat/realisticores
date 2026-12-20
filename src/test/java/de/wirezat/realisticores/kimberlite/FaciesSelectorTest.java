package de.wirezat.realisticores.kimberlite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.ore.ActiveMineral;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FaciesSelectorTest {
    private static final KimberliteParams PARAMS = KimberliteParams.defaults();
    private static final FaciesSelector SELECTOR = new FaciesSelector(PARAMS);
    private static final Pipe PIPE = Pipe.of(0L, 500, 500, 120);

    private static Map<Facies, Integer> histogram(int y, int surfaceY, double wallDistance) {
        Map<Facies, Integer> counts = new EnumMap<>(Facies.class);
        for (int x = 0; x < 120; x++) {
            for (int z = 0; z < 120; z++) {
                counts.merge(SELECTOR.at(PIPE, 440 + x, y, 440 + z, surfaceY, wallDistance), 1, Integer::sum);
            }
        }
        return counts;
    }

    private static Facies dominant(Map<Facies, Integer> counts) {
        return counts.entrySet().stream().max(Map.Entry.comparingByValue()).orElseThrow().getKey();
    }

    @Test
    void topOfThePipeIsWeathered() {
        assertEquals(Facies.WEATHERED, dominant(histogram(60, 66, 0.3)));
    }

    @Test
    void dominantRockFollowsDepthZone() {
        assertEquals(Facies.BRECCIA, dominant(histogram(0, 70, 0.3)));
        assertEquals(Facies.KIMBERLITE, dominant(histogram(-55, 70, 0.3)));
        assertEquals(Facies.VOLCANICLASTIC, dominant(histogram(100, 200, 0.3)));
    }

    @Test
    void rootLiesBelowTheKimberlite() {
        int boundary = PARAMS.pipe().rootY() - PARAMS.pipe().rootDepth();
        assertEquals(Facies.ROOT, dominant(histogram(boundary, 70, 0.3)));
        assertEquals(Facies.KIMBERLITE, dominant(histogram(boundary + 1, 70, 0.3)));
    }

    @Test
    void adamantiteOnlyInTheRoot() {
        List<ActiveMineral> on = TestOres.minerals(KimberlitePipe.ID, mod -> true);
        assertEquals(List.of(Facies.ROOT.name()), on.stream().filter(m -> m.ore().equals("adamantite"))
                .findFirst().orElseThrow().zones());
        assertTrue(on.stream().filter(m -> m.zones().contains(Facies.KIMBERLITE.name()))
                .allMatch(m -> m.zones().contains(Facies.ROOT.name())));
        assertTrue(TestOres.minerals(KimberlitePipe.ID, mod -> false).stream()
                .noneMatch(m -> m.ore().equals("adamantite")));
    }

    @Test
    void contactZoneMixesHostRockAndBreccia() {
        Map<Facies, Integer> counts = histogram(0, 70, 0.95);
        assertTrue(counts.getOrDefault(Facies.HOST, 0) > 1000);
        assertTrue(counts.getOrDefault(Facies.BRECCIA, 0) > 1000);
    }

    @Test
    void serpentinizationIsStrongerBelowTheWeatheringZoneThanDeeper() {
        int band = histogram(30, 70, 0.3).getOrDefault(Facies.SERPENTINIZED, 0);
        int deep = histogram(-30, 70, 0.3).getOrDefault(Facies.SERPENTINIZED, 0);
        assertTrue(band > deep * 2, "band=" + band + " deep=" + deep);
    }
}
