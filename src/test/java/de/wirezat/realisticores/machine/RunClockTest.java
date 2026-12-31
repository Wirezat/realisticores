package de.wirezat.realisticores.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
}
