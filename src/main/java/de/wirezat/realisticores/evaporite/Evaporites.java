package de.wirezat.realisticores.evaporite;

import de.wirezat.realisticores.OreConfig;

/** Shared generator objects of the evaporite basins, rebuilt whenever the config changes. */
public final class Evaporites {
    private static volatile State state;

    private Evaporites() {
    }

    private record State(EvaporiteGenerator generator, EvaporiteCarver carver) {
    }

    /**
     * Gives the shared generator objects, building them from the config on first use.
     *
     * @return the current state
     */
    private static State state() {
        State current = state;
        if (current == null) {
            EvaporiteParams params = EvaporiteConfig.params();
            EvaporiteGenerator generator = new EvaporiteGenerator(params);
            current = new State(generator, new EvaporiteCarver(params, generator,
                    OreConfig.resolved().minerals(EvaporiteBasin.ID)));
            state = current;
        }
        return current;
    }

    /** Drops the cached objects so the next use rebuilds them. */
    public static void invalidate() {
        state = null;
    }

    /**
     * Returns the shared basin generator.
     *
     * @return generator for the active parameters
     */
    public static EvaporiteGenerator generator() {
        return state().generator();
    }

    /**
     * Returns the shared carver.
     *
     * @return carver for the active parameters
     */
    public static EvaporiteCarver carver() {
        return state().carver();
    }
}
