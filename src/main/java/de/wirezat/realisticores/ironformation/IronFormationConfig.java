package de.wirezat.realisticores.ironformation;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the iron formations: the shipped defaults with the frequency and size set in main.toml. */
public final class IronFormationConfig {
    private IronFormationConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor and the belt length and its faults by the
     *     size factor
     */
    public static IronFormationParams params() {
        double size = OreConfig.size(IronFormationDeposit.ID);
        IronFormationParams p = Scaled.with(IronFormationParams.defaults(),
                Scaled.cells(OreConfig.abundance(IronFormationDeposit.ID)), "cellSize");
        p = Scaled.with(p, Scaled.by(size), "length", "maxFaults", "anchorSamples");
        return p;
    }
}
