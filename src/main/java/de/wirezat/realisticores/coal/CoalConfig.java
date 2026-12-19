package de.wirezat.realisticores.coal;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the coal basins: the shipped defaults with the frequency and size set in main.toml. */
public final class CoalConfig {
    private CoalConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor and the basin outline and the faults by
     *     the size factor
     */
    public static CoalParams params() {
        double size = OreConfig.size(CoalBasin.ID);
        CoalParams p = Scaled.with(CoalParams.defaults(), Scaled.cells(OreConfig.abundance(CoalBasin.ID)),
                "basin.cellSize");
        p = Scaled.with(p, Scaled.by(size), "basin.radius", "basin.outlineWavelength", "hardCoal.maxFaults",
                "lignite.maxFaults", "folded.maxFaults");
        return p.sanitized();
    }
}
