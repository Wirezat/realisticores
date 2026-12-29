package de.wirezat.realisticores.worldgen;

import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.world.level.biome.Biome;

/** Reads the terrain and climate of a world position without generating chunks. */
public interface TerrainProbe {
    /**
     * Gives the original terrain height.
     *
     * @param x world X
     * @param z world Z
     * @return Y of the top solid block
     */
    int terrainHeight(int x, int z);

    /**
     * Gives the terrain height from a few samples of the terrain density. It is much cheaper than
     * {@link #terrainHeight(int, int)}, can differ from it by a few blocks and can land below an overhang.
     *
     * @param x world X
     * @param z world Z
     * @return Y of a solid block with air above it, near the top solid block
     */
    default int roughHeight(int x, int z) {
        return terrainHeight(x, z);
    }

    /**
     * Classifies the climate at a position.
     *
     * @param x world X
     * @param z world Z
     * @return climate class of the biome at the terrain surface
     */
    Climate climate(int x, int z);

    /**
     * Tells whether the biome at a position has precipitation.
     *
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return true for biomes with rain or snow, false for dry biomes
     */
    boolean hasPrecipitation(int x, int y, int z);

    /**
     * Gives the sea level of the world.
     *
     * @return Y of the sea surface
     */
    int seaLevel();

    /**
     * Gives the biome the generator places at a position.
     *
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return the biome, empty for probes without a biome source
     */
    default Optional<Holder<Biome>> biome(int x, int y, int z) {
        return Optional.empty();
    }

    /**
     * Tells whether a column lies above the water or right at its edge.
     *
     * @param x world X
     * @param z world Z
     * @return true if the terrain reaches the block below sea level or higher
     */
    default boolean land(int x, int z) {
        return terrainHeight(x, z) >= seaLevel() - 1;
    }
}
