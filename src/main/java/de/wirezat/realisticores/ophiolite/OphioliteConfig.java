package de.wirezat.realisticores.ophiolite;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the ophiolite massifs: the shipped defaults with the frequency and size set in main.toml. */
public final class OphioliteConfig {
    private OphioliteConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor and the massif outline and its chromitite
     *     lenses by the size factor
     */
    public static OphioliteParams params() {
        double size = OreConfig.size(Ophiolite.ID);
        OphioliteParams p = Scaled.with(OphioliteParams.defaults(), Scaled.cells(OreConfig.abundance(Ophiolite.ID)),
                "cells.cellSize");
        p = Scaled.with(p, Scaled.by(size), "body.diameter", "body.edgeWavelength");
        p = Scaled.with(p, Scaled.by(size * size), "pods.count");
        return p;
    }
}
