package de.wirezat.realisticores.machine;

import net.minecraft.util.Mth;

/** Counts a run on the client between two messages of the server. */
public final class RunClock {
    private MachineRun run = MachineRun.IDLE;
    private long since;

    /**
     * Takes over what the server reported.
     *
     * @param run the run
     * @param gameTime game time of the report in ticks
     */
    public void set(MachineRun run, long gameTime) {
        this.run = run;
        this.since = gameTime;
    }

    /**
     * Gives the run as last reported.
     *
     * @return the run
     */
    public MachineRun run() {
        return run;
    }

    /**
     * Gives the progress of the run now.
     *
     * @param gameTime current game time in ticks
     * @param partialTick part of the current tick, 0 to 1
     * @return ticks the run has taken, at most its total
     */
    public float progress(long gameTime, float partialTick) {
        if (run.state() != MachineRun.State.RUNNING) {
            return run.progress();
        }
        return Mth.clamp(run.progress() + (gameTime - since) + partialTick, 0, run.total());
    }
}
