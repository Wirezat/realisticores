package de.wirezat.realisticores.ophiolite;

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

/** Measures the indicator minerals of ophiolite massifs with chromitite lenses a pan finds at a position. */
public final class OphioliteIndicators implements IndicatorSource {
    public static final OphioliteIndicators INSTANCE = new OphioliteIndicators();

    private OphioliteIndicators() {
    }

    @Override
    public PlumeParams plume() {
        return Ophiolites.params().plume();
    }

    @Override
    public CompletableFuture<List<? extends PlumePath<?>>> reaching(long seed, TerrainProbe probe, int seaLevel,
            int minX, int minZ, int maxX, int maxZ) {
        return Ophiolites.plumes().reaching(seed, probe, seaLevel, minX, minZ, maxX, maxZ)
                .thenApply(paths -> paths);
    }

    @Override
    public CompletableFuture<Measurement> measure(ServerLevel level, TerrainProbe probe, BlockPos pos) {
        PlumeParams params = Ophiolites.params().plume();
        return Ophiolites.plumes().reaching(level.getSeed(), probe, level.getSeaLevel(), pos.getX(), pos.getZ(),
                pos.getX(), pos.getZ()).thenApply(paths -> combine(paths, params, level.getSeed(), pos.getX(),
                pos.getZ()));
    }

    /**
     * Measures the strongest trail at a position.
     *
     * @param paths trails that may reach the position
     * @param params trail settings
     * @param seed world seed
     * @param x world X in blocks
     * @param z world Z in blocks
     * @return grains of the trail with the most of the lead indicator there
     */
    static Measurement combine(List<PlumePath<Massif>> paths, PlumeParams params, long seed, int x, int z) {
        PlumePath<Massif> source = Plume.strongest(paths, x, z, params);
        if (source == null) {
            return Measurement.NONE;
        }
        return Measurement.of(source, params, 1.0, seed, x, z);
    }
}
