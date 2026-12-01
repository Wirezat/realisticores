package de.wirezat.realisticores.evaporite;

/**
 * One salt dome rising from the salt layer.
 *
 * @param x axis X in blocks
 * @param z axis Z in blocks
 * @param radius half the width of the head in blocks
 * @param topDepth blocks from the surface down to the head
 * @param cap thickness of the cap rock in blocks
 * @param glacier true if the dome has no cap rock and its salt reaches the surface
 */
public record SaltDome(int x, int z, double radius, int topDepth, int cap, boolean glacier) {
}
