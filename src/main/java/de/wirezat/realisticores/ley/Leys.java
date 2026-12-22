package de.wirezat.realisticores.ley;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.impact.Impacts;

/** Holds the shared ley line objects and rebuilds them after a config change. */
public final class Leys {
    private static volatile LeyCarver carver;

    private Leys() {
    }

    /**
     * Gives the carver, building it from the config on first use.
     *
     * @return the carver
     */
    public static LeyCarver carver() {
        LeyCarver current = carver;
        if (current == null) {
            LeyParams params = LeyConfig.params();
            current = new LeyCarver(params, new LeyLines(Impacts.generator(), params), Impacts.carver(),
                    OreConfig.resolved().minerals(LeyLineDeposit.ID));
            carver = current;
        }
        return current;
    }

    /** Drops the shared objects so the next use rebuilds them from the config. */
    public static void invalidate() {
        carver = null;
    }
}
