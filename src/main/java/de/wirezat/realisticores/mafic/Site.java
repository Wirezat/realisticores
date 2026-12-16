package de.wirezat.realisticores.mafic;

import de.wirezat.realisticores.indicator.TrailSource;

/**
 * Where a mafic intrusion lies and how wide it is, known without reading the terrain.
 *
 * @param x world X of the centre
 * @param z world Z of the centre
 * @param radius half of the long axis in blocks
 * @param aspect short axis as a share of the long axis
 * @param angle turn of the long axis from the X axis in radians
 * @param salt seed of the noise and the veins of this intrusion
 */
public record Site(int x, int z, double radius, double aspect, double angle, long salt) implements TrailSource {
    @Override
    public double outcrop() {
        return radius;
    }
}
