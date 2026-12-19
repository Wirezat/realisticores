package de.wirezat.realisticores.evaporite;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the evaporite basins: the shipped defaults with the frequency and size set in main.toml. */
public final class EvaporiteConfig {
    private EvaporiteConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor and the basin outline, the salt domes and
     *     the emerald faults by the size factor
     */
    public static EvaporiteParams params() {
        double size = OreConfig.size(EvaporiteBasin.ID);
        EvaporiteParams p = Scaled.with(EvaporiteParams.defaults(),
                Scaled.cells(OreConfig.abundance(EvaporiteBasin.ID)), "cells.cellSize");
        p = Scaled.with(p, Scaled.by(size), "basin.radius", "basin.outlineWavelength", "emerald.faults");
        p = Scaled.with(p, Scaled.by(size * size), "domes.count");
        return p;
    }
}
