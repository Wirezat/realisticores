package de.wirezat.realisticores.client;

import java.util.List;

/**
 * What lies in a pan at one moment.
 *
 * @param layers pictures from bottom to top, none for an empty pan
 */
record PanFrame(List<PanLayer> layers) {
    private static final int LEVELS = 5;
    private static final int LEVEL_WATER = 200;

    /**
     * Gives the fill level of a pan.
     *
     * @param water water in millibuckets
     * @return 0 for an empty pan, 1 to 5 with water
     */
    static int level(int water) {
        return Math.min(LEVELS, Math.ceilDiv(water, LEVEL_WATER));
    }

    /**
     * Gives a pan at rest.
     *
     * @param water water in millibuckets
     * @return the flat water of its fill level
     */
    static PanFrame still(int water) {
        int level = level(water);
        return new PanFrame(level == 0 ? List.of() : List.of(PanLayer.of("pan/water/" + level + "_2_0")));
    }
}
