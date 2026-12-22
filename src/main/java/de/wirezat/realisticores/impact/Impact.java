package de.wirezat.realisticores.impact;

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
public record Impact(int x, int z, ImpactSize size, ImpactAngle angle, double azimuth, int diameter, long seed) {
}
