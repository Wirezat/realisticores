package de.wirezat.realisticores.placer;

/**
 * Placer settings.
 *
 * @param enabled whether placers generate at all
 * @param minDensity share of the peak density of a mineral below which no placer forms, 0 to 1
 * @param depth most host blocks replaced from the top of a placer column downwards
 * @param slopeDistance distance in blocks along the trail over which a slope break is measured
 * @param slopeDrop least drop in blocks from upstream to the column that counts as steep
 * @param flatDrop most drop in blocks from the column downstream that still counts as flat
 */
public record PlacerParams(boolean enabled, double minDensity, int depth, int slopeDistance, int slopeDrop,
        int flatDrop) {
    /**
     * Gives the default settings.
     *
     * @return the defaults
     */
    public static PlacerParams defaults() {
        return new PlacerParams(true, 0.05, 2, 8, 4, 1);
    }
}
