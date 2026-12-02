package de.wirezat.realisticores.beachplacer;

/** Holds the beach placer carver built from the current config. */
public final class BeachPlacers {
    private static volatile BeachPlacerCarver carver;

    private BeachPlacers() {
    }

    /**
     * Gives the carver, building it on first use.
     *
     * @return the carver
     */
    public static BeachPlacerCarver carver() {
        BeachPlacerCarver current = carver;
        if (current == null) {
            current = new BeachPlacerCarver(BeachPlacerConfig.params());
            carver = current;
        }
        return current;
    }

    /** Drops the carver and its caches after a config change. */
    public static void invalidate() {
        carver = null;
    }
}
