package de.wirezat.realisticores.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.machine.MachineRun;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class StarCageTest {
    @Test
    void theGrateGlowsWithASignalEvenWithoutAStar() {
        assertEquals(0, StarCage.charge(MachineRun.IDLE, Optional.empty(), 1));
        for (int i = 0; i < 40; i++) {
            float charge = StarCage.charge(MachineRun.IDLE.withPowered(true), Optional.empty(), i / 8F);
            assertTrue(charge >= 0.45F && charge <= 0.8F);
        }
    }
}
