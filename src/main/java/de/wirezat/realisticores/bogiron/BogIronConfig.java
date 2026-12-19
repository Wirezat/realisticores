package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the bog iron: the shipped defaults with the frequency and size set in main.toml. */
public final class BogIronConfig {
    private BogIronConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the crust and lake shares scaled by the abundance factor and the patch size and both
     *     shares by the size factor
     */
    public static BogIronParams params() {
        double size = OreConfig.size(BogIronDeposit.ID);
        BogIronParams p = Scaled.with(BogIronParams.defaults(), Scaled.shares(OreConfig.abundance(BogIronDeposit.ID)),
                "crust.share", "lake.share");
        p = Scaled.with(p, Scaled.by(size), "crust.wavelength");
        p = Scaled.with(p, Scaled.shares(size * size), "crust.share", "lake.share");
        return p;
    }
}
