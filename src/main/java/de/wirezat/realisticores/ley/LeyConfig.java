package de.wirezat.realisticores.ley;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;

/** Parameters of the ley lines: the shipped defaults with the frequency and size set in main.toml. */
public final class LeyConfig {
    private static final double MIN_LINES = 1.0;
    private static final double MAX_LINES = 8.0;

    private LeyConfig() {
    }

    /**
     * Gives the generation parameters.
     *
     * @return the defaults with the lines per crater scaled by the abundance factor, between 1 and 8, and the band
     *     width, node radii and circle radius by the size factor
     */
    public static LeyParams params() {
        double abundance = OreConfig.abundance(LeyLineDeposit.ID);
        LeyParams p = Scaled.with(LeyParams.defaults(),
                v -> Math.min(MAX_LINES, Math.max(MIN_LINES, v * abundance)), "lines");
        return Scaled.with(p, Scaled.by(OreConfig.size(LeyLineDeposit.ID)), "width", "nodeRadius", "runicRadius",
                "circleRadius");
    }
}
