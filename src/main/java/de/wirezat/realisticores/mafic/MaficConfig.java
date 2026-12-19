package de.wirezat.realisticores.mafic;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the mafic intrusions: the shipped defaults with the frequency set in main.toml. */
public final class MaficConfig {
    private MaficConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor
     */
    public static MaficParams params() {
        return Scaled.with(MaficParams.defaults(), Scaled.cells(OreConfig.abundance(MaficIntrusion.ID)),
                "cells.cellSize");
    }
}
