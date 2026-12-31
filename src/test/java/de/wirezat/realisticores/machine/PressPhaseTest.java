package de.wirezat.realisticores.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class PressPhaseTest {
    @Test
    void onlyTheHoldingIsStretched() {
        assertEquals(0.13F, PressPhase.of(26, 4800), 1e-4F);
        assertEquals(0.13F, PressPhase.of(26, 32400), 1e-4F);
        assertEquals(0.4806F, PressPhase.of(2400, 4800), 1e-4F);
        assertEquals(0.83F, PressPhase.of(4766, 4800), 1e-4F);
        assertEquals(1F, PressPhase.of(4800, 4800), 1e-4F);
        assertEquals(0.5F, PressPhase.of(60, 120), 1e-4F);
    }
}
