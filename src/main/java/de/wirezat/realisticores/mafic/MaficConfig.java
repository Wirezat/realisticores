package de.wirezat.realisticores.mafic;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the mafic intrusions: the shipped defaults with the frequency and size set in main.toml. */
public final class MaficConfig {
    private MaficConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor, the intrusion outline and its veins
     *     by the size factor and the depth kept
     */
    public static MaficParams params() {
        double size = OreConfig.size(MaficIntrusion.ID);
        MaficParams p = Scaled.with(MaficParams.defaults(), Scaled.cells(OreConfig.abundance(MaficIntrusion.ID)),
                "cells.cellSize");
        p = Scaled.with(p, Scaled.by(size), "body.radius", "body.edgeWavelength", "veins.count", "veins.length");
        p = Scaled.with(p, Scaled.by(1.0 / size), "body.depthShare");
        return p;
    }
}
