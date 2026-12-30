package de.wirezat.realisticores.ley;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.book.Site;
import de.wirezat.realisticores.book.Sites;
import de.wirezat.realisticores.impact.ImpactCrater;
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

/** Ley line: a straight band of hardened rock from a large crater, with stone circles at its nodes. */
public final class LeyLineDeposit implements DepositType {
    public static final String ID = "ley_line";
    public static final LeyLineDeposit INSTANCE = new LeyLineDeposit();

    private static final Set<String> ZONES = Arrays.stream(Zone.values()).map(Zone::name)
            .collect(Collectors.toUnmodifiableSet());

    private LeyLineDeposit() {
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
        Leys.invalidate();
    }

    @Override
    public void carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        if (craters()) {
            Leys.carver().carve(chunk, seed, probe);
        }
    }

    @Override
    public Optional<Site> site(long seed, TerrainProbe probe, int x, int z) {
        return craters() ? Leys.carver().site(seed, probe, x, z, Sites.REACH) : Optional.empty();
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) -> craters()
                ? Leys.carver().nearestNode(seed, probe, origin.getX(), origin.getZ(), limit)
                        .map(node -> new BlockPos(node.x(), 0, node.z()))
                : Optional.empty()));
    }

    /**
     * Tells whether the craters the lines start from are generated.
     *
     * @return true if the impact crater deposit is active
     */
    public static boolean craters() {
        return OreConfig.resolved().active(ImpactCrater.ID);
    }
}
