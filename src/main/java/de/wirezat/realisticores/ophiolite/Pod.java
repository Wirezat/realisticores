package de.wirezat.realisticores.ophiolite;

/**
 * One chromitite lens in the peridotite core of a massif, an ellipsoid that follows the ground.
 *
 * @param x world X of the centre
 * @param depth blocks from the surface of a column down to the centre
 * @param z world Z of the centre
 * @param halfLong half of the length in blocks
 * @param halfWide half of the width in blocks
 * @param halfHigh half of the thickness in blocks
 * @param cos cosine of the turn of the long axis from the X axis
 * @param sin sine of the turn of the long axis from the X axis
 */
public record Pod(double x, double depth, double z, double halfLong, double halfWide, double halfHigh,
        double cos, double sin) {
}
