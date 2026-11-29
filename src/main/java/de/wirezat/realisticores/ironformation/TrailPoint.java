package de.wirezat.realisticores.ironformation;

import de.wirezat.realisticores.indicator.TrailSource;

/**
 * One source of a pan trail on the outcrop belt of an iron formation.
 *
 * @param x world X
 * @param z world Z
 * @param outcrop radius of the stretch of belt the source covers in blocks
 * @param manganese true if the formation carries a manganese layer
 */
public record TrailPoint(int x, int z, double outcrop, boolean manganese) implements TrailSource {
    @Override
    public boolean sheds(String indicator) {
        return manganese || !indicator.equals("pyrolusite");
    }
}
