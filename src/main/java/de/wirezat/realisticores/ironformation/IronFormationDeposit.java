package de.wirezat.realisticores.ironformation;

import de.wirezat.realisticores.book.Site;
import de.wirezat.realisticores.book.Sites;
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

/** Iron formation: a rare, huge tilted layer of banded iron ore on cratons, some with a manganese layer. */
public final class IronFormationDeposit implements DepositType {
    public static final String ID = "iron_formation";
    public static final IronFormationDeposit INSTANCE = new IronFormationDeposit();

    private static final Set<String> ZONES = Arrays.stream(Zone.values()).filter(zone -> zone != Zone.HOST)
            .map(Zone::name).collect(Collectors.toUnmodifiableSet());

    private IronFormationDeposit() {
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
        IronFormation.invalidate();
    }

    @Override
    public void carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        IronFormation.carver().carve(chunk, seed, probe);
    }

    @Override
    public Optional<Site> site(long seed, TerrainProbe probe, int x, int z) {
        return IronFormation.generator().formationAlong(seed, probe, x, z, Sites.REACH)
                .map(found -> new Site(found.x(), found.z(), found.x(), found.z(), false));
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) -> IronFormation.generator()
                .nearest(seed, probe, origin.getX(), origin.getZ(), limit)
                .map(formation -> new BlockPos(formation.x(), 0, formation.z()))));
    }

    @Override
    public Optional<IndicatorSource> indicators() {
        return Optional.of(IronFormationIndicators.INSTANCE);
    }
}
