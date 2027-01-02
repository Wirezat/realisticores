package de.wirezat.realisticores.machine;

import static de.wirezat.realisticores.machine.MachineRun.IDLE;
import static de.wirezat.realisticores.machine.MachineRun.State.PAUSED;
import static de.wirezat.realisticores.machine.MachineRun.State.RUNNING;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

class RunSignalTest {
    private static MachineRun run(MachineRun.State state, int progress, Item tint) {
        return new MachineRun(state, progress, 200, tint, Items.AIR, Items.AIR, 0);
    }

    @Test
    void residualHeatIsNotWork() {
        assertEquals(MachineRun.State.IDLE, MachineRun.state(false, true, 40));
        assertEquals(MachineRun.State.IDLE, MachineRun.state(true, false, 0));
        assertEquals(RUNNING, MachineRun.state(true, true, 1));
        assertEquals(PAUSED, MachineRun.state(true, false, 40));
    }

    @Test
    void onlyTurningPointsAreSent() {
        RunSignal signal = new RunSignal();
        assertTrue(signal.changed(run(RUNNING, 1, Items.IRON_INGOT)));
        assertFalse(signal.changed(run(RUNNING, 2, Items.IRON_INGOT)));
        assertTrue(signal.changed(run(PAUSED, 2, Items.IRON_INGOT)));
        assertTrue(signal.changed(run(RUNNING, 3, Items.IRON_INGOT)));
        assertTrue(signal.changed(run(RUNNING, 0, Items.IRON_INGOT)));
        assertTrue(signal.changed(run(RUNNING, 1, Items.GOLD_INGOT)));
        assertTrue(signal.changed(IDLE));
        assertFalse(signal.changed(IDLE));
    }

    @Test
    void theStartOfTheCoolingIsSentAndItsInterruption() {
        RunSignal signal = new RunSignal();
        MachineRun run = run(RUNNING, 80, Items.IRON_INGOT);
        signal.changed(run);
        assertTrue(signal.changed(run.cooling(0, 0)));
        assertFalse(signal.changed(run.cooling(0, 0)));
        assertTrue(signal.changed(run.cooling(1, 120)));
        assertFalse(signal.changed(run.cooling(2, 120)));
        assertTrue(signal.changed(run.cooling(0, 0)));
    }

    @Test
    void clientsHearAboutStarRedstoneAndOtherOres() {
        RunSignal signal = new RunSignal();
        assertTrue(signal.changed(IDLE.withStar(true)));
        assertFalse(signal.changed(IDLE.withStar(true)));
        assertTrue(signal.changed(IDLE.withStar(true).withPowered(true)));
        assertTrue(signal.changed(IDLE.withStar(true)));
        MachineRun run = run(RUNNING, 10, Items.IRON_INGOT).withStar(true);
        signal.changed(run.withInputs(Items.RAW_IRON, Items.AIR));
        assertTrue(signal.changed(run.withInputs(Items.RAW_GOLD, Items.AIR)));
    }
}
