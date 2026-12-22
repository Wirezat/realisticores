package de.wirezat.realisticores.impact;

import de.wirezat.realisticores.indicator.IndicatorSource;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.LocateTarget;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Impact crater: an old meteorite crater of breccia and melt glass with meteoric iron and fantasy ores. */
public final class ImpactCrater implements DepositType {
    public static final String ID = "impact_crater";
    public static final ImpactCrater INSTANCE = new ImpactCrater();

    private static final Set<String> ZONES = Arrays.stream(Zone.values()).filter(zone -> zone != Zone.HOST)
            .map(Zone::name).collect(Collectors.toUnmodifiableSet());

    private ImpactCrater() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public Set<String> zones() {
        return ZONES;
    }

    @Override
    public void invalidate() {
        Impacts.invalidate();
    }

    @Override
    public void carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        Impacts.carver().carve(chunk, seed, probe);
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) -> Impacts.carver()
                .nearest(seed, probe, origin.getX(), origin.getZ(), limit)
                .map(impact -> new BlockPos(impact.x(), 0, impact.z()))));
    }

    @Override
    public Optional<IndicatorSource> indicators() {
        return Optional.of(ImpactIndicators.INSTANCE);
    }
}
