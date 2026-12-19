package de.wirezat.realisticores.porphyry;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the porphyry copper deposits: the shipped defaults with the frequency set in main.toml. */
public final class PorphyryConfig {
    private PorphyryConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor
     */
    public static PorphyryParams params() {
        return Scaled.with(PorphyryParams.defaults(), Scaled.cells(OreConfig.abundance(PorphyryCopper.ID)), "cellSize");
    }
}
