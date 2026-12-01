package de.wirezat.realisticores.laterite;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.MineralConfig;
import de.wirezat.realisticores.ophiolite.Ophiolite;
import de.wirezat.realisticores.ophiolite.Ophiolites;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.LocateTarget;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Laterite: the tropical weathering profile on flat savanna and jungle plateaus, nickel laterite over massifs. */
public final class Laterite implements DepositType {
    public static final String ID = "laterite";
    public static final Laterite INSTANCE = new Laterite();

    private static final int SEARCH_LIMIT = 4096;
    private static final Set<String> ZONES = Set.of("CRUST", "BAUXITE", "MOTTLED", "SAPROLITE", "LIMONITE",
            "NICKEL_SAPROLITE");

    private Laterite() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public ModConfigSpec spec() {
        return LateriteConfig.SPEC;
    }

    @Override
    public MineralConfig minerals() {
        return LateriteConfig.MINERALS;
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
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) -> LateriteLocate.bauxite(
                        Laterites.carver(), seed, probe, origin.getX(), origin.getZ(), Math.min(SEARCH_LIMIT, limit))),
                new LocateTarget("nickel_laterite", (seed, probe, origin, limit) -> OreConfig.resolved()
                        .active(Ophiolite.ID) ? LateriteLocate.nickel(Laterites.carver(), Ophiolites.generator(),
                        seed, probe, origin.getX(), origin.getZ(), limit) : Optional.empty()));
    }
}
