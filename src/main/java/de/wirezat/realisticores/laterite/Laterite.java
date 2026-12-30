package de.wirezat.realisticores.laterite;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.book.Site;
import de.wirezat.realisticores.config.Scaled;
import de.wirezat.realisticores.ophiolite.Ophiolite;
import de.wirezat.realisticores.ophiolite.Ophiolites;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.LocateTarget;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;

/** Laterite: the tropical weathering profile on flat savanna and jungle plateaus, nickel laterite over massifs. */
public final class Laterite implements DepositType {
    public static final String ID = "laterite";
    public static final Laterite INSTANCE = new Laterite();

    private static final int SEARCH_LIMIT = 14000;
    private static final Set<String> ZONES = Set.of("CRUST", "BAUXITE", "MOTTLED", "SAPROLITE", "LIMONITE",
            "NICKEL_SAPROLITE", "ROOT_SOIL", "LUSH_ROOTS");

    private Laterite() {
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
        Laterites.invalidate();
    }

    @Override
    public void carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        Laterites.carver().carve(chunk, seed, probe);
    }

    @Override
    public Optional<Site> site(long seed, TerrainProbe probe, int x, int z) {
        return Optional.of(new Site(x, z, x, z, true));
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) -> LateriteLocate.bauxite(
                        Laterites.carver(), seed, probe, origin.getX(), origin.getZ(),
                        Math.min(Scaled.reach(SEARCH_LIMIT, OreConfig.abundance(ID)), limit))),
                new LocateTarget("nickel_laterite", (seed, probe, origin, limit) -> OreConfig.resolved()
                        .active(Ophiolite.ID) ? LateriteLocate.nickel(Laterites.carver(), Ophiolites.generator(),
                        seed, probe, origin.getX(), origin.getZ(), limit) : Optional.empty()));
    }

    /**
     * Finds a bauxite lens near a position for a map, not always the nearest one: looks at one area of 128 blocks
     * after the other and only closer where its middle is tropical.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param origin position the search starts from
     * @param limit search limit in blocks
     * @return the column, Y has no meaning; empty if none was found
     */
    public static Optional<BlockPos> nearby(long seed, TerrainProbe probe, BlockPos origin, int limit) {
        return LateriteLocate.bauxiteNearby(Laterites.carver(), seed, probe, origin.getX(), origin.getZ(),
                Math.min(Scaled.reach(SEARCH_LIMIT, OreConfig.abundance(ID)), limit));
    }
}
