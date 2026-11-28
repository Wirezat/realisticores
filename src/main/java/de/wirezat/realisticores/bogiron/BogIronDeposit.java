package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.config.MineralConfig;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.LocateTarget;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Bog iron: crusts in wet lowland and lake ore in shallow lakes, spread over the terrain without sites. */
public final class BogIronDeposit implements DepositType {
    public static final String ID = "bog_iron";
    public static final BogIronDeposit INSTANCE = new BogIronDeposit();

    private static final int SEARCH_LIMIT = 2048;
    private static final int SEARCH_STEP = 8;
    private static final Set<String> ZONES = Set.of("CRUST", "LAKE_BED", "SUBSOIL", "LAKE_MUD");

    private BogIronDeposit() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public ModConfigSpec spec() {
        return BogIronConfig.SPEC;
    }

    @Override
    public MineralConfig minerals() {
        return BogIronConfig.MINERALS;
    }

    @Override
    public Set<String> zones() {
        return ZONES;
    }

    @Override
    public void invalidate() {
        BogIron.invalidate();
    }

    @Override
    public void carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        BogIron.carver().carve(chunk, seed, seaLevel);
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) ->
                nearest(seed, probe, origin.getX(), origin.getZ(), Math.min(SEARCH_LIMIT, limit))));
    }

    /**
     * Walks square rings around a position until a column would hold crust or lake ore.
     *
     * @param seed world seed
     * @param probe terrain source without biome tags, so the swamp bonus is left out
     * @param x world X of the centre
     * @param z world Z of the centre
     * @param radius search limit in blocks
     * @return the first column found, Y has no meaning; empty if none lies within the radius
     */
    static Optional<BlockPos> nearest(long seed, TerrainProbe probe, int x, int z, int radius) {
        BogField field = BogIron.carver().field();
        for (int ring = 0; ring <= radius; ring += SEARCH_STEP) {
            for (int dx = -ring; dx <= ring; dx += SEARCH_STEP) {
                for (int dz = -ring; dz <= ring; dz += SEARCH_STEP) {
                    if (Math.max(Math.abs(dx), Math.abs(dz)) != ring) {
                        continue;
                    }
                    int ground = probe.terrainHeight(x + dx, z + dz);
                    Site site = new Site(ground, probe.seaLevel(), Math.max(0, probe.seaLevel() - ground),
                            probe.climate(x + dx, z + dz), false, false);
                    if (field.crust(seed, x + dx, z + dz, site).isPresent()
                            || field.lakeBed(seed, x + dx, z + dz, site)) {
                        return Optional.of(new BlockPos(x + dx, 0, z + dz));
                    }
                }
            }
        }
        return Optional.empty();
    }
}
