package de.wirezat.realisticores.ophiolite;

import de.wirezat.realisticores.indicator.TrailSource;

/**
 * One ophiolite massif: an elliptic lens of serpentinite and peridotite below the surface.
 *
 * @param x world X of the centre
 * @param z world Z of the centre
 * @param halfLong half of the long axis in blocks
 * @param halfShort half of the short axis in blocks
 * @param angle turn of the long axis from the X axis in radians
 * @param depth blocks from the surface to the bottom of the lens at its middle
 */
public record Massif(int x, int z, double halfLong, double halfShort, double angle, int depth)
        implements TrailSource {
    @Override
    public double outcrop() {
        return halfShort;
    }
}
