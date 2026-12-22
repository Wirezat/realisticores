package de.wirezat.realisticores.impact;

import de.wirezat.realisticores.indicator.TrailSource;
import java.util.OptionalDouble;

/**
 * One impact crater, known from the seed alone.
 *
 * @param x world X of the centre
 * @param z world Z of the centre
 * @param size size class
 * @param angle impact angle
 * @param azimuth flight direction in radians
 * @param diameter rim diameter in blocks
 * @param seed seed of the crater's own details
 */
public record Impact(int x, int z, ImpactSize size, ImpactAngle angle, double azimuth, int diameter, long seed)
        implements TrailSource {
    @Override
    public double outcrop() {
        return diameter / 2.0;
    }

    @Override
    public OptionalDouble heading() {
        return OptionalDouble.of(azimuth);
    }
}
