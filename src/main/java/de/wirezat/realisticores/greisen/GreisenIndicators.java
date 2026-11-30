package de.wirezat.realisticores.greisen;

import de.wirezat.realisticores.indicator.IndicatorSource;
import de.wirezat.realisticores.indicator.Measurement;
import de.wirezat.realisticores.indicator.Plume;
import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.indicator.PlumePath;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/** Indicator grains of the granite domes. */
public final class GreisenIndicators implements IndicatorSource {
    public static final GreisenIndicators INSTANCE = new GreisenIndicators();

    private GreisenIndicators() {
    }

    @Override
    public PlumeParams plume() {
        return Greisen.params().plume();
    }

    @Override
    public CompletableFuture<List<? extends PlumePath<?>>> reaching(long seed, TerrainProbe probe, int seaLevel,
            int minX, int minZ, int maxX, int maxZ) {
        return Greisen.plumesReaching(seed, probe, seaLevel, minX, minZ, maxX, maxZ).thenApply(paths -> paths);
    }

    @Override
    public CompletableFuture<Measurement> measure(ServerLevel level, TerrainProbe probe, BlockPos pos) {
        PlumeParams params = Greisen.params().plume();
        return Greisen.plumesReaching(level.getSeed(), probe, level.getSeaLevel(), pos.getX(), pos.getZ(),
                pos.getX(), pos.getZ())
                .thenApply(paths -> combine(paths, params, level.getSeed(), pos.getX(), pos.getZ()));
    }

    /**
     * Measures the strongest trail at a position.
     *
     * @param paths trails reaching the position
     * @param params trail settings
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return the measurement, {@link Measurement#NONE} without a trail
     */
    static Measurement combine(List<PlumePath<Dome>> paths, PlumeParams params, long seed, int x, int z) {
        PlumePath<Dome> source = Plume.strongest(paths, x, z, params);
        if (source == null) {
            return Measurement.NONE;
        }
        double grade = source.source().grade() == DomeGrade.BARREN ? 0.0 : source.source().grade();
        return Measurement.of(source, params, grade, seed, x, z);
    }
}
