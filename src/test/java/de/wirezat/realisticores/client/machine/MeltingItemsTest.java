package de.wirezat.realisticores.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.util.List;
import org.junit.jupiter.api.Test;

class MeltingItemsTest {
    private static List<Integer> inputs(boolean first, boolean second) {
        return MeltingItems.CRUCIBLE.at(0.2F, first, second).stream().map(ThrownItems.Thrown::input).toList();
    }

    @Test
    void theThirdOfFourItemsIsTheSecondInput() {
        assertEquals(List.of(0, 0, 0, 0), inputs(true, false));
        assertEquals(List.of(0, 0, 1, 0), inputs(true, true));
        assertEquals(List.of(1, 1, 1, 1), inputs(false, true));
    }

    @Test
    void itemsFlyFromTheirSlotToTheirPlace() {
        ThrownItems.Thrown start = MeltingItems.CRUCIBLE.at(0.0051F, true, false).getFirst();
        assertEquals(18, start.x(), 0.5F);
        assertEquals(26, start.y(), 0.5F);
        assertEquals(44, MeltingItems.CRUCIBLE.at(0.0051F, false, true).getFirst().y(), 0.5F);
        ThrownItems.Thrown landed = MeltingItems.CRUCIBLE.at(0.2F, true, false).getFirst();
        assertEquals(89.5F, landed.x(), 0.01F);
        assertEquals(41, landed.y(), 0.01F);
        assertEquals(10, landed.size(), 0.01F);
    }

    @Test
    void allItemsMeltBeforeTheFurnaceIsEmptied() {
        assertFalse(MeltingItems.CRUCIBLE.at(0.55F, true, false).isEmpty());
        assertEquals(List.of(), MeltingItems.CRUCIBLE.at(0.6F, true, false));
        assertFalse(MeltingItems.SHAFT_FURNACE.at(0.65F, true, false).isEmpty());
        assertEquals(List.of(), MeltingItems.SHAFT_FURNACE.at(0.72F, true, false));
    }
}
