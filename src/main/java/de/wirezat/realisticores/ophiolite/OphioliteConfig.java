package de.wirezat.realisticores.ophiolite;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the ophiolite massifs: the shipped defaults with the frequency set in main.toml. */
public final class OphioliteConfig {
    private OphioliteConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor
     */
    public static OphioliteParams params() {
        return Scaled.with(OphioliteParams.defaults(), Scaled.cells(OreConfig.abundance(Ophiolite.ID)),
                "cells.cellSize");
    }
}
