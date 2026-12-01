package de.wirezat.realisticores.saltpan;

/**
 * What the salt pan rule needs to know about one column.
 *
 * @param groundY top solid block
 * @param water true if water stands on the ground
 * @param dry true if the surface biome is in the evaporite tag
 * @param factor 0 outside the pan, rising to 1 inside it; the ground rises to its own height where it falls
 * @param level Y of the pan floor where the factor is 1, not rounded
 * @param coast true if an ocean or beach lies within the coast reach
 */
public record PanColumn(int groundY, boolean water, boolean dry, double factor, double level, boolean coast) {
}
