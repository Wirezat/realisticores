package de.wirezat.realisticores.ley;

/**
 * A node of the ley line network.
 *
 * @param x world X
 * @param z world Z
 * @param craterCentre true at the centre of a crater, false where two lines of different craters cross
 */
public record LeyNode(int x, int z, boolean craterCentre) {
}
