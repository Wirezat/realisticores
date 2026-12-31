package de.wirezat.realisticores.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MachineWindowTest {
    @Test
    void remainingTimeRoundsUp() {
        assertEquals("0:10", MachineWindow.remaining(0, 200));
        assertEquals("0:01", MachineWindow.remaining(199, 200));
        assertEquals("27:00", MachineWindow.remaining(0, 32400));
    }

    @Test
    void barFillsWithTheRun() {
        assertEquals(0, MachineWindow.barHeight(0, 0));
        assertEquals(29, MachineWindow.barHeight(100, 200));
        assertEquals(58, MachineWindow.barHeight(200, 200));
    }
}
