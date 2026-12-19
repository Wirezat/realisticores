package de.wirezat.realisticores.laterite;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the laterite: the shipped defaults with the frequency set in main.toml. */
public final class LateriteConfig {
    private LateriteConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the share of plateaus with a profile scaled by the abundance factor
     */
    public static LateriteParams params() {
        return Scaled.with(LateriteParams.defaults(), Scaled.shares(OreConfig.abundance(Laterite.ID)),
                "plateau.presence");
    }
}
