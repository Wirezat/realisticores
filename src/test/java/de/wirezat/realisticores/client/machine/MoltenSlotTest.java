package de.wirezat.realisticores.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MoltenSlotTest {
    @Test
    void aFullLoadFillsTheSlotAndARestStaysVisible() {
        assertEquals(16, MoltenSlot.height(360));
        assertEquals(8, MoltenSlot.height(180));
        assertEquals(1, MoltenSlot.height(10));
    }

    @Test
    void theBarSinksWhileTheMetalCools() {
        assertEquals(14, MoltenSlot.barHeight(120, 120));
        assertEquals(7, MoltenSlot.barHeight(60, 120));
        assertEquals(1, MoltenSlot.barHeight(1, 120));
    }
}
