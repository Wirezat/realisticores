package de.wirezat.realisticores.ironformation;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the iron formations: the shipped defaults with the frequency set in main.toml. */
public final class IronFormationConfig {
    private IronFormationConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor
     */
    public static IronFormationParams params() {
        return Scaled.with(IronFormationParams.defaults(), Scaled.cells(OreConfig.abundance(IronFormationDeposit.ID)),
                "cellSize");
    }
}
