package de.wirezat.realisticores.saltpan;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the salt pans: the shipped defaults with the frequency set in main.toml. */
public final class SaltPanConfig {
    private SaltPanConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the pan share scaled by the abundance factor
     */
    public static SaltPanParams params() {
        return Scaled.with(SaltPanParams.defaults(), Scaled.shares(OreConfig.abundance(SaltPan.ID)), "share");
    }
}
