package de.wirezat.realisticores.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

class RunClockTest {
    private static MachineRun run(MachineRun.State state, int progress) {
        return new MachineRun(state, progress, 200, Items.IRON_INGOT, Items.AIR, Items.AIR, 0);
    }

    @Test
    void clockCountsOnlyWhileRunning() {
        RunClock clock = new RunClock();
        clock.set(run(MachineRun.State.RUNNING, 10), 1000);
        assertEquals(25.5F, clock.progress(1015, 0.5F));
        assertEquals(200F, clock.progress(5000, 0F));
        clock.set(run(MachineRun.State.PAUSED, 40), 1000);
        assertEquals(40F, clock.progress(1015, 0.5F));
    }

    @Test
    void clockCountsTheCoolingOnceItHasBegun() {
        RunClock clock = new RunClock();
        clock.set(run(MachineRun.State.RUNNING, 200).cooling(0, 0), 1000);
        assertEquals(0F, clock.progress(1015, 0.5F));
        clock.set(run(MachineRun.State.RUNNING, 200).cooling(0, 120), 1000);
        assertEquals(15.5F, clock.progress(1015, 0.5F));
    }

    @Test
    void pointInTheRunIsPassedOnceAndNotWhenItWasAlreadyOver() {
        RunClock clock = new RunClock();
        clock.set(run(MachineRun.State.RUNNING, 98), 1000);
        clock.tick(1001);
        assertFalse(clock.passed(0.5F));
        clock.tick(1002);
        assertTrue(clock.passed(0.5F));
        clock.tick(1003);
        assertFalse(clock.passed(0.5F));
        clock.set(run(MachineRun.State.RUNNING, 150), 1000);
        clock.tick(1001);
        assertFalse(clock.passed(0.5F));
    }
}
