package de.wirezat.realisticores.greisen;

import de.wirezat.realisticores.indicator.PlumePath;
import de.wirezat.realisticores.indicator.Plumes;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Shared generator objects of the granite greisen, rebuilt whenever the config changes. */
public final class Greisen {
    private static volatile State state;

    private Greisen() {
    }

    private record State(GreisenParams params, DomeGenerator generator, GreisenShape shape, Plumes<Dome> plumes) {
    }

    /**
     * Gives the shared generator objects, building them from the config on first use.
     *
     * @return the current state
     */
    private static State state() {
        State current = state;
        if (current == null) {
            GreisenParams params = GreisenConfig.params();
            DomeGenerator generator = new DomeGenerator(params);
            current = new State(params, generator, new GreisenShape(params), new Plumes<>(params.plume(),
                    params.cellSize(), generator::domesNear));
            state = current;
        }
        return current;
    }

    /** Drops the cached objects so the next use rebuilds them. */
    public static void invalidate() {
        state = null;
    }

    /**
     * Returns the shared dome generator.
     *
     * @return generator for the active parameters
     */
    public static DomeGenerator generator() {
        return state().generator();
    }

    /**
     * Returns the shared shape model.
     *
     * @return shape model with the vein swarms of the active parameters
     */
    public static GreisenShape shape() {
        return state().shape();
    }

    /**
     * Returns the active parameters.
     *
     * @return parameters read from the config
     */
    public static GreisenParams params() {
        return state().params();
    }

    /**
     * Gives the trails of the domes.
     *
     * @return the trail cache
     */
    public static Plumes<Dome> plumes() {
        return state().plumes();
    }

    /**
     * Collects the indicator trails of the domes that can reach an area, tracing missing ones in the background.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param seaLevel Y of the sea surface
     * @param minX west edge of the area in blocks
     * @param minZ north edge of the area in blocks
     * @param maxX east edge of the area in blocks
     * @param maxZ south edge of the area in blocks
     * @return future of the trails
     */
    public static CompletableFuture<List<PlumePath<Dome>>> plumesReaching(long seed, TerrainProbe probe,
            int seaLevel, int minX, int minZ, int maxX, int maxZ) {
        return state().plumes().reaching(seed, probe, seaLevel, minX, minZ, maxX, maxZ);
    }
}
