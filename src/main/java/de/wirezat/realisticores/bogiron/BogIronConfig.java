package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the bog iron: the shipped defaults with the frequency set in main.toml. */
public final class BogIronConfig {
    private BogIronConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the crust and lake shares scaled by the abundance factor
     */
    public static BogIronParams params() {
        return Scaled.with(BogIronParams.defaults(), Scaled.shares(OreConfig.abundance(BogIronDeposit.ID)),
                "crust.share", "lake.share");
    }
}
