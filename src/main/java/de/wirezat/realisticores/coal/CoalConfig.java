package de.wirezat.realisticores.coal;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the coal basins: the shipped defaults with the frequency set in main.toml. */
public final class CoalConfig {
    private CoalConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor
     */
    public static CoalParams params() {
        return Scaled.with(CoalParams.defaults(), Scaled.cells(OreConfig.abundance(CoalBasin.ID)),
                "basin.cellSize").sanitized();
    }
}
