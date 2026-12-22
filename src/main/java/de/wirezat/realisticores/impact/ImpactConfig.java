package de.wirezat.realisticores.impact;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the impact craters: the shipped defaults with the frequency and size set in main.toml. */
public final class ImpactConfig {
    private ImpactConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with both cell sizes scaled by the abundance factor and both diameters by the size factor
     */
    public static ImpactParams params() {
        ImpactParams p = Scaled.with(ImpactParams.defaults(), Scaled.cells(OreConfig.abundance(ImpactCrater.ID)),
                "small.cellSize", "large.cellSize");
        return Scaled.with(p, Scaled.by(OreConfig.size(ImpactCrater.ID)), "small.diameter", "large.diameter");
    }
}
