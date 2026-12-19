package de.wirezat.realisticores.saltpan;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the salt pans: the shipped defaults with the frequency and size set in main.toml. */
public final class SaltPanConfig {
    private SaltPanConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the pan share scaled by the abundance factor and the patch size and the pan share by
     *     the size factor
     */
    public static SaltPanParams params() {
        double size = OreConfig.size(SaltPan.ID);
        SaltPanParams p = Scaled.with(SaltPanParams.defaults(), Scaled.shares(OreConfig.abundance(SaltPan.ID)),
                "share");
        p = Scaled.with(p, Scaled.by(size), "wavelength");
        p = Scaled.with(p, Scaled.shares(size * size), "share");
        return p;
    }
}
