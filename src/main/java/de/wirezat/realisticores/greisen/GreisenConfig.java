package de.wirezat.realisticores.greisen;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the granite greisen: the shipped defaults with the frequency set in main.toml. */
public final class GreisenConfig {
    private GreisenConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor
     */
    public static GreisenParams params() {
        return Scaled.with(GreisenParams.defaults(), Scaled.cells(OreConfig.abundance(GraniteGreisen.ID)), "cellSize");
    }
}
