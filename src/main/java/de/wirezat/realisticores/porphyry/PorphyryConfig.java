package de.wirezat.realisticores.porphyry;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the porphyry copper deposits: the shipped defaults with the frequency and size set in main.toml. */
public final class PorphyryConfig {
    private static final double MAX_RADIUS_FACTOR = 1.6;

    private PorphyryConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the cell size scaled by the abundance factor, the spacing by the size factor and the
     *     radius by at most 1.6, which keeps the molybdenite core above the bottom of the deposit
     */
    public static PorphyryParams params() {
        double size = OreConfig.size(PorphyryCopper.ID);
        PorphyryParams p = Scaled.with(PorphyryParams.defaults(), Scaled.cells(OreConfig.abundance(PorphyryCopper.ID)),
                "cellSize");
        p = Scaled.with(p, Scaled.by(size), "spacing");
        p = Scaled.with(p, Scaled.by(Math.min(size, MAX_RADIUS_FACTOR)), "radius");
        return p;
    }
}
