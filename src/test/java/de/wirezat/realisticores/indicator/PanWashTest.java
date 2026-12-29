package de.wirezat.realisticores.indicator;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;
import org.junit.jupiter.api.Test;

class PanWashTest {
    @Test
    void onlyAFindWithoutSilkTouchBreaksTheBlock() {
        Grains find = new Grains(Map.of("pyrope", 1));
        assertFalse(PanItem.breaksBlock(Grains.NONE, false));
        assertTrue(PanItem.breaksBlock(find, false));
        assertFalse(PanItem.breaksBlock(find, true));
    }
}
