package de.wirezat.realisticores.ironformation;

import de.wirezat.realisticores.worldgen.Fault;
import java.util.List;

/**
 * One iron formation: a tilted layer whose top meets the ground along the outcrop belt.
 *
 * @param x world X of the belt centre
 * @param z world Z of the belt centre
 * @param strike direction of the belt in radians; the layer dips to the left of it
 * @param length length of the belt in blocks
 * @param dip dip of the layer in radians
 * @param topY Y of the top of the iron layer on the strike line through the centre
 * @param iron thickness of the iron layer in blocks
 * @param manganese thickness of the manganese layer in blocks, 0 without one
 * @param footwall thickness of the quartzite below in blocks
 * @param hanging thickness of the black shale on top in blocks
 * @param faults faults across the belt, measured from the centre
 * @param salt seed part of this formation for its noise
 */
public record Formation(int x, int z, double strike, int length, double dip, int topY, int iron, int manganese,
        int footwall, int hanging, List<Fault> faults, long salt) {
}
