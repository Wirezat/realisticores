package de.wirezat.realisticores.impact;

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

/** Measures the crater dust a pan finds downrange of an impact crater. */
public final class ImpactIndicators implements IndicatorSource {
    public static final ImpactIndicators INSTANCE = new ImpactIndicators();

    private ImpactIndicators() {
    }

    @Override
    public PlumeParams plume() {
        return Impacts.params().plume();
    }

    @Override
    public CompletableFuture<List<? extends PlumePath<?>>> reaching(long seed, TerrainProbe probe, int seaLevel,
            int minX, int minZ, int maxX, int maxZ) {
        return Impacts.plumes().reaching(seed, probe, seaLevel, minX, minZ, maxX, maxZ).thenApply(paths -> paths);
    }

    @Override
    public CompletableFuture<Measurement> measure(ServerLevel level, TerrainProbe probe, BlockPos pos) {
        PlumeParams params = Impacts.params().plume();
        return Impacts.plumes().reaching(level.getSeed(), probe, level.getSeaLevel(), pos.getX(), pos.getZ(),
                pos.getX(), pos.getZ()).thenApply(paths -> {
                    PlumePath<Impact> source = Plume.strongest(paths, pos.getX(), pos.getZ(), params);
                    return source == null ? Measurement.NONE
                            : Measurement.of(source, params, 1.0, level.getSeed(), pos.getX(), pos.getZ());
                });
    }
}
