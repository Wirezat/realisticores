package de.wirezat.realisticores.saltpan;

import de.wirezat.realisticores.worldgen.NoiseRank;
import de.wirezat.realisticores.worldgen.SplitMix64;
import java.util.Optional;

/** Decides per block column whether and how high a salt crust lies; pure, without world access. */
public final class SaltPanField {
    private static final long PAN_SALT = 0x53414C5450414EL;
    private static final long GYPSUM_SALT = 0x53414C5447595053L;
    private static final long RIM_SALT = 0x53414C5452494DL;
    private static final double GYPSUM_WAVELENGTH = 16.0;

    private final SaltPanParams params;

    /**
     * Creates the rule.
     *
     * @param params generation settings
     */
    public SaltPanField(SaltPanParams params) {
        this.params = params;
    }

    /**
     * The crust of a column.
     *
     * @param inland true for an inland pan, false for a coastal sabkha
     * @param gypsum blocks of gypsum under the crust
     * @param top Y of the crust: the pan level inside the pan, rising to the own ground towards its edge
     */
    public record Crust(boolean inland, int gypsum, int top) {
    }

    /**
     * Tells whether a column is levelled by the pan.
     *
     * @param column the column
     * @return true inside the pan and on its bank, on dry land without water
     */
    public boolean levelled(PanColumn column) {
        return !column.water() && column.dry() && column.factor() > 0.0;
    }

    /**
     * Gives the height a levelled column is brought to.
     *
     * @param column the column
     * @return Y of its top block: the pan level inside the pan, rising to the own ground towards its edge
     */
    public int top(PanColumn column) {
        return (int) Math.round(column.level() + (1.0 - column.factor()) * (column.groundY() - column.level()));
    }

    /**
     * Finds the crust of a column: only where the pan factor passes a threshold that wiggles by noise, so the
     * crust edge runs irregularly across the bank.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param column the column
     * @return the crust, empty on the bank, outside the pan, on water and outside dry biomes
     */
    public Optional<Crust> crust(long seed, int x, int z, PanColumn column) {
        double rim = params.rim().lerp(NoiseRank.rank(seed ^ RIM_SALT, x, z, params.rimWavelength()));
        if (!levelled(column) || column.factor() <= rim) {
            return Optional.empty();
        }
        int span = params.gypsum().max() - params.gypsum().min() + 1;
        int gypsum = params.gypsum().clamp(params.gypsum().min()
                + (int) (NoiseRank.rank(seed ^ GYPSUM_SALT, x, z, GYPSUM_WAVELENGTH) * span));
        return Optional.of(new Crust(!column.coast(), gypsum, top(column)));
    }

    /**
     * Tells whether a minor crust ore lies in a column: inside its own noise patches, then by chance.
     *
     * @param seed world seed
     * @param ore ore id, so each ore has its own patches
     * @param x world X
     * @param z world Z
     * @param fraction share of the inland crust the ore takes
     * @return true where the ore replaces the salt crust
     */
    public boolean patch(long seed, String ore, int x, int z, double fraction) {
        long oreSeed = seed ^ ore.hashCode();
        return NoiseRank.rank(oreSeed, x, z, params.patchWavelength()) < params.patchShare()
                && SplitMix64.unit(SplitMix64.hash(oreSeed ^ PAN_SALT, x, z)) < fraction / params.patchShare();
    }
}
