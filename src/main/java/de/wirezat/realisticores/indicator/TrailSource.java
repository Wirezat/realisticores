package de.wirezat.realisticores.indicator;

import java.util.OptionalDouble;

/** A deposit at the head of an indicator trail. */
public interface TrailSource {
    /**
     * Gives the X of the deposit centre.
     *
     * @return centre X in blocks
     */
    int x();

    /**
     * Gives the Z of the deposit centre.
     *
     * @return centre Z in blocks
     */
    int z();

    /**
     * Gives how far the deposit reaches from its centre at the surface.
     *
     * @return outcrop radius in blocks
     */
    double outcrop();

    /**
     * Tells whether the source sheds an indicator mineral into its trail.
     *
     * @param indicator indicator id
     * @return true by default
     */
    default boolean sheds(String indicator) {
        return true;
    }

    /**
     * Gives how rich the placers fed by this source are in a mineral.
     *
     * @param indicator indicator id
     * @return factor on the placer chance, 1 by default
     */
    default double placerFactor(String indicator) {
        return 1.0;
    }

    /**
     * Gives the fixed heading of the trail.
     *
     * @return heading in radians, empty to follow the regional flow direction
     */
    default OptionalDouble heading() {
        return OptionalDouble.empty();
    }
}
