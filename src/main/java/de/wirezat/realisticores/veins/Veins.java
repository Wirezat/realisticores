package de.wirezat.realisticores.veins;

import de.wirezat.realisticores.indicator.PlumePath;
import de.wirezat.realisticores.indicator.Plumes;
import de.wirezat.realisticores.porphyry.Porphyry;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.concurrent.CompletableFuture;

/** Shared generator objects of the ore veins, rebuilt whenever the config changes. */
public final class Veins {
    private static volatile State state;

    private Veins() {
    }

    private record State(VeinParams params, DistrictGenerator generator, VeinShape shape, Plumes<District> plumes) {
    }

    /**
     * Gives the shared generator objects, building them from the config on first use.
     *
     * @return the current state
     */
    private static State state() {
        State current = state;
        if (current == null) {
            VeinParams params = VeinConfig.params();
            DistrictGenerator generator = new DistrictGenerator(params,
                    (seed, probe, minX, minZ, maxX, maxZ) -> Porphyry.generator().bodiesNear(seed, probe, minX, minZ,
                            maxX, maxZ));
            current = new State(params, generator, new VeinShape(params),
                    new Plumes<>(params.plume(), params.cellSize(), generator::districtsNear));
            state = current;
        }
        return current;
    }

    /** Drops the cached objects so the next use rebuilds them. */
    public static void invalidate() {
        state = null;
    }

    /**
     * Returns the shared district generator.
     *
     * @return generator for the active parameters
     */
    public static DistrictGenerator generator() {
        return state().generator();
    }

    /**
     * Returns the shared shape model.
     *
     * @return shape model with the vein swarms of the active parameters
     */
    public static VeinShape shape() {
        return state().shape();
    }

    /**
     * Returns the active parameters.
     *
     * @return parameters read from the config
     */
    public static VeinParams params() {
        return state().params();
    }

    /**
     * Gives the trails of the districts.
     *
     * @return the trail cache
     */
    public static Plumes<District> plumes() {
        return state().plumes();
    }

    /**
     * Collects the indicator trails of the districts that can reach an area, tracing missing ones in the background.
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
    public static CompletableFuture<List<PlumePath<District>>> plumesReaching(long seed, TerrainProbe probe,
            int seaLevel, int minX, int minZ, int maxX, int maxZ) {
        return state().plumes().reaching(seed, probe, seaLevel, minX, minZ, maxX, maxZ);
    }
}
