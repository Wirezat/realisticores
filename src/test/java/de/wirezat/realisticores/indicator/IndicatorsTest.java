package de.wirezat.realisticores.indicator;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.wirezat.realisticores.ore.Indicator;
import org.junit.jupiter.api.Test;

class IndicatorsTest {
    @Test
    void mineralOfSeveralDepositsCountsOnce() {
        assertEquals(Indicators.all().size(), Indicators.all().stream().map(Indicator::id).distinct().count());
    }
}
