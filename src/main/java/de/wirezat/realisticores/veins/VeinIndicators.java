package de.wirezat.realisticores.veins;

import de.wirezat.realisticores.greisen.DomeGrade;
import de.wirezat.realisticores.indicator.GradeTone;
import de.wirezat.realisticores.indicator.Grains;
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

/** Indicator grains of the ore vein districts; the gold tone shows whether a district is barren, poor or rich. */
public final class VeinIndicators implements IndicatorSource {
    public static final VeinIndicators INSTANCE = new VeinIndicators();

    private VeinIndicators() {
    }

    @Override
    public PlumeParams plume() {
        return Veins.params().plume();
    }

    @Override
    public CompletableFuture<List<? extends PlumePath<?>>> reaching(long seed, TerrainProbe probe, int seaLevel,
            int minX, int minZ, int maxX, int maxZ) {
        return Veins.plumesReaching(seed, probe, seaLevel, minX, minZ, maxX, maxZ).thenApply(paths -> paths);
    }

    @Override
    public CompletableFuture<Measurement> measure(ServerLevel level, TerrainProbe probe, BlockPos pos) {
        PlumeParams params = Veins.params().plume();
        return Veins.plumesReaching(level.getSeed(), probe, level.getSeaLevel(), pos.getX(), pos.getZ(),
                pos.getX(), pos.getZ())
                .thenApply(paths -> combine(paths, params, level.getSeed(), pos.getX(), pos.getZ()));
    }

    /**
     * Measures the strongest trail at a position and tones the lead indicator by the grade of its district.
     *
     * @param paths trails reaching the position
     * @param params trail settings
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return the measurement, {@link Measurement#NONE} without a trail
     */
    static Measurement combine(List<PlumePath<District>> paths, PlumeParams params, long seed, int x, int z) {
        PlumePath<District> source = Plume.strongest(paths, x, z, params);
        if (source == null) {
            return Measurement.NONE;
        }
        Grains grains = Grains.measure(Plume.densities(source, x, z, params), seed, x, z);
        double grade = source.source().grade() == DomeGrade.BARREN ? 0.0 : source.source().grade();
        return new Measurement(grains, grains.isEmpty() ? null : source,
                GradeTone.of(grade, grains.get(params.lead().id())));
    }
}
