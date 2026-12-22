package de.wirezat.realisticores.ley;

/**
 * A straight ley line from its crater outwards.
 *
 * @param x0 world X of the start, the crater centre
 * @param z0 world Z of the start
 * @param x1 world X of the far end
 * @param z1 world Z of the far end
 */
public record LeyLine(double x0, double z0, double x1, double z1) {
}
