package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.OreConfig;

/** Shared generator objects of bog iron generation, rebuilt whenever the config changes. */
public final class BogIron {
    private static volatile State state;

    private BogIron() {
    }

    private record State(BogIronParams params, BogCarver carver) {
    }

    /**
     * Gives the shared generator objects, building them from the config on first use.
     *
     * @return the current state
     */
    private static State state() {
        State current = state;
        if (current == null) {
            BogIronParams params = BogIronConfig.params();
            current = new State(params, new BogCarver(params, OreConfig.resolved().minerals(BogIronDeposit.ID)));
            state = current;
        }
        return current;
    }

    /** Drops the cached objects so the next use rebuilds them. */
    public static void invalidate() {
        state = null;
    }

    /**
     * Returns the active generation parameters.
     *
     * @return parameters read from the config
     */
    public static BogIronParams params() {
        return state().params();
    }

    /**
     * Returns the shared carver with its field and surface rules.
     *
     * @return carver for the active parameters and ore selection
     */
    public static BogCarver carver() {
        return state().carver();
    }
}
