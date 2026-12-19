package de.wirezat.realisticores.evaporite;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the evaporite basins: the shipped defaults with the frequency set in main.toml. */
public final class EvaporiteConfig {
    private EvaporiteConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor
     */
    public static EvaporiteParams params() {
        return Scaled.with(EvaporiteParams.defaults(), Scaled.cells(OreConfig.abundance(EvaporiteBasin.ID)),
                "cells.cellSize");
    }
}
