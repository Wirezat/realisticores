package de.wirezat.realisticores.greisen;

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

/** The granite greisen deposit: granite domes with a greisen cap, a vein swarm and rare skarn lenses with marble. */
public final class GraniteGreisen implements DepositType {
    public static final String ID = "granite_greisen";
    public static final GraniteGreisen INSTANCE = new GraniteGreisen();

    private static final Set<String> ZONES = Arrays.stream(Zone.values()).map(Zone::name)
            .collect(Collectors.toUnmodifiableSet());

    private GraniteGreisen() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public ModConfigSpec spec() {
        return GreisenConfig.SPEC;
    }

    @Override
    public MineralConfig minerals() {
        return GreisenConfig.MINERALS;
    }

    @Override
    public Set<String> zones() {
        return ZONES;
    }

    @Override
    public void invalidate() {
        Greisen.invalidate();
    }

    @Override
    public void carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        GreisenCarver.carve(chunk, seed, probe);
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) -> Greisen.generator()
                .nearest(seed, probe, origin.getX(), origin.getZ(), limit)
                .map(dome -> new BlockPos(dome.x(), 0, dome.z()))));
    }

    @Override
    public Optional<IndicatorSource> indicators() {
        return Optional.of(GreisenIndicators.INSTANCE);
    }
}
