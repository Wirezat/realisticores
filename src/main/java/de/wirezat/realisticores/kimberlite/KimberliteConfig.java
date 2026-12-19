package de.wirezat.realisticores.kimberlite;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the kimberlite pipes: the shipped defaults with the frequency set in main.toml. */
public final class KimberliteConfig {
    private KimberliteConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor
     */
    public static KimberliteParams params() {
        return Scaled.with(KimberliteParams.defaults(), Scaled.cells(OreConfig.abundance(KimberlitePipe.ID)),
                "field.cellSize").sanitized();
    }
}
