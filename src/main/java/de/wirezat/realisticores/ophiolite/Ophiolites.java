package de.wirezat.realisticores.ophiolite;

import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.Optional;

/** Shared generator objects of the ophiolite massifs, rebuilt whenever the config changes. */
public final class Ophiolites {
    private static volatile State state;

    private Ophiolites() {
    }

    private record State(MassifGenerator generator, OphioliteCarver carver) {
    }

    /**
     * Gives the shared generator objects, building them from the config on first use.
     *
     * @return the current state
     */
    private static State state() {
        State current = state;
        if (current == null) {
            OphioliteParams params = OphioliteConfig.params();
            MassifGenerator generator = new MassifGenerator(params);
            current = new State(generator, new OphioliteCarver(params, generator));
            state = current;
        }
        return current;
    }

    /** Drops the cached objects so the next use rebuilds them. */
    public static void invalidate() {
        state = null;
    }

    /**
     * Returns the shared massif generator.
     *
     * @return generator for the active parameters
     */
    public static MassifGenerator generator() {
        return state().generator();
    }

    /**
     * Returns the shared carver.
     *
     * @return carver for the active parameters
     */
    public static OphioliteCarver carver() {
        return state().carver();
    }

    /**
     * Finds the massif under a column.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return the massif whose footprint holds the column, empty if none does
     */
    public static Optional<Massif> massifAt(long seed, TerrainProbe probe, int x, int z) {
        return generator().massifAt(seed, probe, x, z);
    }
}
