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
        return now.state() != before.state() || now.progress() < before.progress() || now.total() != before.total()
                || now.tint() != before.tint() || now.byproduct() != before.byproduct() || now.seed() != before.seed()
                || now.crystals() != before.crystals();
    }
}
