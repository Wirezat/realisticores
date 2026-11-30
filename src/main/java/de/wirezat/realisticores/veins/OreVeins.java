package de.wirezat.realisticores.veins;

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

/** The ore veins: steep quartz veins graded by depth under an andesite cover, with a hot spring at the surface. */
public final class OreVeins implements DepositType {
    public static final String ID = "ore_veins";
    public static final OreVeins INSTANCE = new OreVeins();

    private static final Set<String> ZONES = Arrays.stream(Zone.values()).map(Zone::name)
            .collect(Collectors.toUnmodifiableSet());

    private OreVeins() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public ModConfigSpec spec() {
        return VeinConfig.SPEC;
    }

    @Override
    public MineralConfig minerals() {
        return VeinConfig.MINERALS;
    }

    @Override
    public Set<String> zones() {
        return ZONES;
    }

    @Override
    public void invalidate() {
        Veins.invalidate();
    }

    @Override
    public void carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        VeinCarver.carve(chunk, seed, probe);
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) -> Veins.generator()
                .nearest(seed, probe, origin.getX(), origin.getZ(), limit)
                .map(district -> new BlockPos(district.x(), 0, district.z()))));
    }

    @Override
    public Optional<IndicatorSource> indicators() {
        return Optional.of(VeinIndicators.INSTANCE);
    }
}
