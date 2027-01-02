package de.wirezat.realisticores.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class ThrownItemsTest {
    private static List<Integer> inputs(float time, boolean first, boolean second) {
        return ThrownItems.at(time, first, second).stream().map(ThrownItems.Thrown::input).toList();
    }

    @Test
    void oneInputThrowsAllFourAndTwoTakeTurns() {
        assertEquals(List.of(0, 0, 0, 0), inputs(0.2F, true, false));
        assertEquals(List.of(0, 1, 0, 1), inputs(0.2F, true, true));
        assertEquals(List.of(1, 1, 1, 1), inputs(0.2F, false, true));
    }

    @Test
    void itemsStartInTheirSlotShrinkAndBurn() {
        assertEquals(List.of(), inputs(0, true, false));
        assertEquals(8, ThrownItems.at(0.2F, true, false).getFirst().size(), 0.01F);
        assertEquals(List.of(), inputs(0.45F, true, false));
    }

    @Test
    void theStarHasTimeToLeaveThePan() {
        assertTrue(ThrownItems.landing(0) * 200 >= 14);
        assertTrue(ThrownItems.landing(3) < 0.17F);
    }
}
