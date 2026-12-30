package de.wirezat.realisticores.indicator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class PanYieldTest {
    @Test
    void theDepositWithTheMostGrainsWins() {
        Measurement weak = new Measurement(new Grains(Map.of("pyrope", 40)), null, null);
        Measurement strong = new Measurement(new Grains(Map.of("zircon", 30, "rutile", 20)), null, null);
        assertSame(strong, PanYield.strongest(List.of(weak, strong)));
        assertSame(Measurement.NONE, PanYield.strongest(List.of()));
    }

    @Test
    void switchedOffIndicatorIsDropped() {
        Measurement measured = new Measurement(new Grains(Map.of("pyrope", 40, "diamond", 3)), null,
                new IndicatorLook("pyrope", "pyrope_violet"));
        Grains kept = PanYield.without(measured, Set.of("diamond")).grains();
        assertEquals(40, kept.get("pyrope"));
        assertEquals(0, kept.get("diamond"));
        assertEquals(measured.look(), PanYield.without(measured, Set.of("diamond")).look());
        assertNull(PanYield.without(measured, Set.of("pyrope")).look());
    }

    @Test
    void aMeasurementKeepsItsDeposit() {
        Measurement measured = new Measurement(new Grains(Map.of("pyrope", 40, "diamond", 3)), null, null)
                .withDeposit("kimberlite_pipe");
        assertEquals("kimberlite_pipe", PanYield.without(measured, Set.of("diamond")).deposit());
    }
}
