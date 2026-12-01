package de.wirezat.realisticores.laterite;

/**
 * What the field rule needs to know about one block column.
 *
 * @param groundY top solid block before carving
 * @param water true if water stands on the ground
 * @param factor taper factor of the plateau, 0 off the plateau, 1 at full thickness
 * @param overMassif true if an ophiolite massif lies under the column
 */
public record Column(int groundY, boolean water, double factor, boolean overMassif) {
}
