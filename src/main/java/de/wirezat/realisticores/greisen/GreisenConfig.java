package de.wirezat.realisticores.greisen;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the granite greisen: the shipped defaults with the frequency and size set in main.toml. */
public final class GreisenConfig {
    private GreisenConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor and the domes and their vein swarms by
     *     the size factor
     */
    public static GreisenParams params() {
        double size = OreConfig.size(GraniteGreisen.ID);
        GreisenParams p = Scaled.with(GreisenParams.defaults(), Scaled.cells(OreConfig.abundance(GraniteGreisen.ID)),
                "cellSize");
        p = Scaled.with(p, Scaled.by(size), "spacing", "radius", "capRadius", "veins", "veinLength");
        return p;
    }
}
