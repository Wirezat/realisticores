package de.wirezat.realisticores.indicator;

import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** A deposit that sheds indicator grains into the sediment around it. */
public interface IndicatorSource {
    /**
     * Gives the trail settings of this deposit kind.
     *
     * @return current trail settings
     */
    PlumeParams plume();

    /**
     * Collects the trails of this deposit kind that can reach an area, tracing missing ones in the background.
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
    CompletableFuture<List<? extends PlumePath<?>>> reaching(long seed, TerrainProbe probe, int seaLevel, int minX,
            int minZ, int maxX, int maxZ);

    /**
     * Measures the grains of this deposit kind at a position, possibly in the background.
     *
     * @param level the world, an active overworld
     * @param probe reader for the original terrain
     * @param pos the sediment block being panned
     * @return future of the measurement, {@link Measurement#NONE} without grains
     */
    CompletableFuture<Measurement> measure(ServerLevel level, TerrainProbe probe, BlockPos pos);
}
