package de.wirezat.realisticores.ophiolite;

import de.wirezat.realisticores.config.MineralConfig;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.LocateTarget;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Ophiolite massifs: lenses of serpentinite and peridotite with barren soil, worldwide and denser in the tropics. */
public final class Ophiolite implements DepositType {
    public static final String ID = "ophiolite";
    public static final Ophiolite INSTANCE = new Ophiolite();

    private Ophiolite() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public ModConfigSpec spec() {
        return OphioliteConfig.SPEC;
    }

    @Override
    public MineralConfig minerals() {
        return OphioliteConfig.MINERALS;
    }

    @Override
    public Set<String> zones() {
        return Set.of();
    }

    @Override
    public void invalidate() {
        Ophiolites.invalidate();
    }

    @Override
    public void carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        Ophiolites.carver().carve(chunk, seed, probe);
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) -> Ophiolites.generator()
                .nearest(seed, probe, origin.getX(), origin.getZ(), limit)
                .map(massif -> new BlockPos(massif.x(), 0, massif.z()))));
    }
}
