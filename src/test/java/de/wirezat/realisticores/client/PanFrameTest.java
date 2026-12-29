package de.wirezat.realisticores.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PanFrameTest {
    @ParameterizedTest
    @CsvSource({"0, 0", "1, 1", "200, 1", "201, 2", "400, 2", "600, 3", "700, 4", "800, 4", "900, 5", "1000, 5"})
    void levelChangesEveryTwoWashes(int water, int level) {
        assertEquals(level, PanFrame.level(water));
    }

    @Test
    void stillPanShowsOnlyItsWater() {
        assertEquals(List.of(), PanFrame.still(0).layers());
        assertEquals(List.of(PanLayer.of("pan/water/3_2_0")), PanFrame.still(600).layers());
    }
}
