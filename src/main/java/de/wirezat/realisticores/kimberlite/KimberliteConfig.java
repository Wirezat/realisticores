package de.wirezat.realisticores.kimberlite;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the kimberlite pipes: the shipped defaults with the frequency and size set in main.toml. */
public final class KimberliteConfig {
    private KimberliteConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor and the fields and their pipes by the
     *     size factor
     */
    public static KimberliteParams params() {
        double size = OreConfig.size(KimberlitePipe.ID);
        KimberliteParams p = Scaled.with(KimberliteParams.defaults(),
                Scaled.cells(OreConfig.abundance(KimberlitePipe.ID)), "field.cellSize");
        p = Scaled.with(p, Scaled.by(size), "field.radius", "field.minSpacing", "pipe.medianDiameter", "pipe.diameter");
        return p.sanitized();
    }
}
