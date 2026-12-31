package de.wirezat.realisticores.machine;

/** Decides on the server when clients have to hear about a run: only at its turning points, not every tick. */
public final class RunSignal {
    private MachineRun last = MachineRun.IDLE;

    /**
     * Compares a run with the one of the last call and remembers it.
     *
     * @param now the run in this tick
     * @return true if more has changed than the time that passed
     */
    public boolean changed(MachineRun now) {
        MachineRun before = last;
        last = now;
        return now.progress() < before.progress() || !now.at(0, now.total()).equals(before.at(0, before.total()));
    }
}
