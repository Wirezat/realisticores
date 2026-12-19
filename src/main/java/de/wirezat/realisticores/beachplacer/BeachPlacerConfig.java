package de.wirezat.realisticores.beachplacer;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the beach placers: the shipped defaults with the frequency and size set in main.toml. */
public final class BeachPlacerConfig {
    private BeachPlacerConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the province share scaled by the abundance factor and the lens length along the coast
     *     and the lens share by the size factor
     */
    public static BeachPlacerParams params() {
        double size = OreConfig.size(BeachPlacer.ID);
        BeachPlacerParams p = Scaled.with(BeachPlacerParams.defaults(),
                Scaled.shares(OreConfig.abundance(BeachPlacer.ID)), "lens.provinceShare");
        p = Scaled.with(p, Scaled.shares(size * size), "lens.share");
        return p;
    }
}
