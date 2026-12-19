package de.wirezat.realisticores.veins;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the ore veins: the shipped defaults with the frequency and size set in main.toml. */
public final class VeinConfig {
    private VeinConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor and the districts and their veins by the
     *     size factor
     */
    public static VeinParams params() {
        double size = OreConfig.size(OreVeins.ID);
        VeinParams p = Scaled.with(VeinParams.defaults(), Scaled.cells(OreConfig.abundance(OreVeins.ID)), "cellSize");
        p = Scaled.with(p, Scaled.by(size), "spacing", "porphyryDistance", "radius", "veins", "veinLength");
        return p;
    }
}
