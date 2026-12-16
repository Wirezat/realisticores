package de.wirezat.realisticores.mafic;

import de.wirezat.realisticores.config.MineralConfig;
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
import net.neoforged.neoforge.common.ModConfigSpec;

/** Mafic intrusion: a flat layered bowl of gabbro, norite and peridotite on cratons with chromium and platinum. */
public final class MaficIntrusion implements DepositType {
    public static final String ID = "mafic_intrusion";
    public static final MaficIntrusion INSTANCE = new MaficIntrusion();

    private static final Set<String> ZONES = Arrays.stream(Zone.values()).filter(zone -> zone != Zone.HOST)
            .map(Zone::name).collect(Collectors.toUnmodifiableSet());

    private MaficIntrusion() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public ModConfigSpec spec() {
        return MaficConfig.SPEC;
    }

    @Override
    public MineralConfig minerals() {
        return MaficConfig.MINERALS;
    }

    @Override
    public Set<String> zones() {
        return ZONES;
    }

    @Override
    public void invalidate() {
        MaficIntrusions.invalidate();
    }

    @Override
    public void carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        MaficIntrusions.carver().carve(chunk, seed, probe);
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) -> MaficIntrusions.generator()
                .nearest(seed, probe, origin.getX(), origin.getZ(), limit)
                .map(site -> new BlockPos(site.x(), 0, site.z()))));
    }

    @Override
    public Optional<IndicatorSource> indicators() {
        return Optional.of(MaficIndicators.INSTANCE);
    }
}
