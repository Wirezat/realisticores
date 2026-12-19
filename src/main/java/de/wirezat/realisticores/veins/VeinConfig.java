package de.wirezat.realisticores.veins;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the ore veins: the shipped defaults with the frequency set in main.toml. */
public final class VeinConfig {
    private VeinConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor
     */
    public static VeinParams params() {
        return Scaled.with(VeinParams.defaults(), Scaled.cells(OreConfig.abundance(OreVeins.ID)), "cellSize");
    }
}
