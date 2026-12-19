package de.wirezat.realisticores.beachplacer;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the beach placers: the shipped defaults with the frequency set in main.toml. */
public final class BeachPlacerConfig {
    private BeachPlacerConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the province share scaled by the abundance factor
     */
    public static BeachPlacerParams params() {
        return Scaled.with(BeachPlacerParams.defaults(), Scaled.shares(OreConfig.abundance(BeachPlacer.ID)),
                "lens.provinceShare");
    }
}
