package de.wirezat.realisticores.saltpan;

import de.wirezat.realisticores.OreConfig;

/** Shared generator objects of the salt pans, rebuilt whenever the config changes. */
public final class SaltPans {
    private static volatile SaltPanCarver carver;

    private SaltPans() {
    }

    /**
     * Returns the shared carver with its field rule and area caches, building it from the config on first use.
     *
     * @return carver for the active parameters and ore selection
     */
    public static SaltPanCarver carver() {
        SaltPanCarver current = carver;
        if (current == null) {
            SaltPanParams params = SaltPanConfig.params();
            current = new SaltPanCarver(params, new PanArea(params), OreConfig.resolved().minerals(SaltPan.ID));
            carver = current;
        }
        return current;
    }

    /** Drops the cached carver so the next use rebuilds it. */
    public static void invalidate() {
        carver = null;
    }
}
