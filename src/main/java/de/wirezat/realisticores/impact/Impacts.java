package de.wirezat.realisticores.impact;

import de.wirezat.realisticores.OreConfig;

/** Holds the shared impact crater objects and rebuilds them after a config change. */
public final class Impacts {
    private static volatile State state;

    private Impacts() {
    }

    /**
     * The shared objects built from one config.
     *
     * @param params generation settings
     * @param generator source of the craters
     * @param carver the carver
     */
    private record State(ImpactParams params, ImpactGenerator generator, ImpactCarver carver) {
    }

    /**
     * Gives the shared objects, building them from the config on first use.
     *
     * @return the current state
     */
    private static State state() {
        State current = state;
        if (current == null) {
            ImpactParams params = ImpactConfig.params();
            ImpactGenerator generator = new ImpactGenerator(params);
            current = new State(params, generator,
                    new ImpactCarver(params, generator, OreConfig.resolved().minerals(ImpactCrater.ID)));
            state = current;
        }
        return current;
    }

    /** Drops the shared objects so the next use rebuilds them from the config. */
    public static void invalidate() {
        state = null;
    }

    /**
     * Gives the current settings.
     *
     * @return the settings
     */
    public static ImpactParams params() {
        return state().params();
    }

    /**
     * Gives the crater generator.
     *
     * @return the generator
     */
    public static ImpactGenerator generator() {
        return state().generator();
    }

    /**
     * Gives the carver.
     *
     * @return the carver
     */
    public static ImpactCarver carver() {
        return state().carver();
    }
}
