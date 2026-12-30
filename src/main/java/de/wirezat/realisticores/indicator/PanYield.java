package de.wirezat.realisticores.indicator;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.ore.Deposits;
import de.wirezat.realisticores.worldgen.LevelTerrainProbe;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

/** Measures which indicator grains the sediment holds at a position. */
public final class PanYield {
    private PanYield() {
    }

    /**
     * Measures a position in the background; trails not traced yet can take seconds.
     *
     * @param level the world
     * @param pos the sediment block being panned
     * @return future of the strongest measurement of all active deposits that shed indicator grains
     */
    public static CompletableFuture<Measurement> measure(ServerLevel level, BlockPos pos) {
        Optional<TerrainProbe> probe = LevelTerrainProbe.of(level);
        if (level.dimension() != Level.OVERWORLD || probe.isEmpty()) {
            return CompletableFuture.completedFuture(Measurement.NONE);
        }
        OreConfig.Resolved config = OreConfig.resolved();
        List<CompletableFuture<Measurement>> measurements = Deposits.ALL.stream()
                .filter(deposit -> config.active(deposit.id()) && deposit.indicators().isPresent())
                .map(deposit -> deposit.indicators().orElseThrow().measure(level, probe.get(), pos)
                        .thenApply(measured -> without(measured, config.indicatorsOff(deposit.id()))
                                .withDeposit(deposit.id()))).toList();
        return CompletableFuture.allOf(measurements.toArray(CompletableFuture[]::new))
                .thenApply(done -> strongest(measurements.stream().map(CompletableFuture::join).toList()));
    }

    /**
     * Drops the grains of indicators whose ore is switched off.
     *
     * @param measured measurement of one deposit kind
     * @param off indicator ids to drop
     * @return the measurement without those grains; without a source if nothing is left
     */
    static Measurement without(Measurement measured, Set<String> off) {
        if (off.isEmpty()) {
            return measured;
        }
        Map<String, Integer> kept = new HashMap<>(measured.grains().tenths());
        kept.keySet().removeAll(off);
        Grains grains = new Grains(kept);
        IndicatorLook look = measured.look() != null && off.contains(measured.look().indicator()) ? null
                : measured.look();
        return new Measurement(grains, grains.isEmpty() ? null : measured.source(), look, measured.deposit());
    }

    /**
     * Picks the measurement with the most grains.
     *
     * @param measurements one measurement per deposit kind
     * @return the strongest one, {@link Measurement#NONE} without any
     */
    static Measurement strongest(List<Measurement> measurements) {
        return measurements.stream().max(Comparator.comparingInt(measurement -> measurement.grains().total()))
                .orElse(Measurement.NONE);
    }
}
