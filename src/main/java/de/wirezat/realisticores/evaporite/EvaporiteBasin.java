package de.wirezat.realisticores.evaporite;

import de.wirezat.realisticores.config.MineralConfig;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.LocateTarget;
import de.wirezat.realisticores.worldgen.Fault;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Evaporite basins under dry biomes: layered salt, salt domes with gypsum cap rock, emerald in folded basins. */
public final class EvaporiteBasin implements DepositType {
    public static final String ID = "evaporite_basin";
    public static final EvaporiteBasin INSTANCE = new EvaporiteBasin();
    private static final Set<String> ZONES = Arrays.stream(Zone.values()).map(Zone::name)
            .collect(Collectors.toUnmodifiableSet());

    private EvaporiteBasin() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public ModConfigSpec spec() {
        return EvaporiteConfig.SPEC;
    }

    @Override
    public MineralConfig minerals() {
        return EvaporiteConfig.MINERALS;
    }

    @Override
    public Set<String> zones() {
        return ZONES;
    }

    @Override
    public void invalidate() {
        Evaporites.invalidate();
    }

    @Override
    public void carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        Evaporites.carver().carve(chunk, seed, probe);
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) -> Evaporites.generator()
                        .nearest(seed, probe, origin.getX(), origin.getZ(), limit, b -> true)
                        .map(b -> new BlockPos(b.x(), 0, b.z()))),
                new LocateTarget("salt_dome", (seed, probe, origin, limit) -> Evaporites.generator()
                        .nearest(seed, probe, origin.getX(), origin.getZ(), limit, b -> !b.domes().isEmpty())
                        .map(b -> nearestDome(b, origin))),
                new LocateTarget("emerald", (seed, probe, origin, limit) -> Evaporites.generator()
                        .nearest(seed, probe, origin.getX(), origin.getZ(), limit,
                                b -> b.folded() && !b.faults().isEmpty())
                        .map(EvaporiteBasin::veinPoint)));
    }

    /**
     * Gives the dome of a basin nearest to a position.
     *
     * @param b the basin, with at least one dome
     * @param origin the position
     * @return axis of the nearest dome, Y has no meaning
     */
    private static BlockPos nearestDome(Evaporite b, BlockPos origin) {
        SaltDome best = b.domes().stream().min(Comparator.comparingDouble(
                d -> Math.hypot(d.x() - origin.getX(), d.z() - origin.getZ()))).orElseThrow();
        return new BlockPos(best.x(), 0, best.z());
    }

    /**
     * Gives the point of the first emerald vein nearest to the basin centre.
     *
     * @param b a folded basin with faults
     * @return the foot of the perpendicular from the centre onto the fault, Y has no meaning
     */
    static BlockPos veinPoint(Evaporite b) {
        Fault f = b.faults().get(0);
        return new BlockPos((int) Math.round(b.x() + f.normalX() * f.distance()), 0,
                (int) Math.round(b.z() + f.normalZ() * f.distance()));
    }
}
