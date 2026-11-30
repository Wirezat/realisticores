package de.wirezat.realisticores.indicator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import de.wirezat.realisticores.ore.Look;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class IndicatorLookTest {
    private record Source(int x, int z, double outcrop) implements TrailSource {
    }

    private static final Look GOLD = new Look(true, List.of("gold_angular", "gold_rounded", "gold_flaky"));
    private static final PlumeParams PARAMS = new PlumeParams(16.0, 2000.0, 0.7, 0.2, 8.0, 0.05, 1.5, 0.7, 0.0,
            12.0, List.of(new PlumeParams.IndicatorParams("chalcopyrite", 80.0, 0.5, Optional.empty()),
                    new PlumeParams.IndicatorParams("gold", 300.0, 0.3, Optional.of(GOLD))));

    private static PlumePath<?> trail(double factor) {
        return new PlumePath<>(new Source(0, 0, 0.0), new double[] {0.0, 1000.0}, new double[] {0.0, 0.0},
                new double[] {0.0, 1000.0}, factor);
    }

    @Test
    void wayIsScaledByTheTrailFactor() {
        assertEquals(200.0, Plume.travelled(trail(0.5), 100.0, 0.0), 1e-9);
        assertEquals(new IndicatorLook("gold", "gold_flaky"),
                IndicatorLook.of(trail(0.5), 100, 0, PARAMS, new Grains(Map.of("gold", 3)), 1.0));
    }

    @Test
    void noLookWithoutItsGrains() {
        assertNull(IndicatorLook.of(trail(1.0), 0, 0, PARAMS, new Grains(Map.of("chalcopyrite", 30)), 1.0));
    }
}
