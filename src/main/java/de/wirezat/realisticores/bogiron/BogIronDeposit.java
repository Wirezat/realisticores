package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.Scaled;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.LocateTarget;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;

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
    public Optional<de.wirezat.realisticores.book.Site> site(long seed, TerrainProbe probe, int x, int z) {
        return Optional.of(new de.wirezat.realisticores.book.Site(x, z, x, z, true));
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) ->
                nearest(seed, probe, origin.getX(), origin.getZ(),
                        Math.min(Scaled.reach(SEARCH_LIMIT, OreConfig.abundance(ID)), limit))));
    }

    /**
     * Walks the edges of square rings around a position until a column would hold crust or lake ore.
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
            int side = Math.max(1, ring / SEARCH_STEP * 2);
            for (int k = 0; k < side * 4; k++) {
                int edge = k / side;
                int along = -ring + (k % side) * SEARCH_STEP;
                int dx = edge == 0 ? along : edge == 1 ? ring : edge == 2 ? -along : -ring;
                int dz = edge == 0 ? -ring : edge == 1 ? along : edge == 2 ? ring : -along;
                if (hit(field, seed, probe, x + dx, z + dz)) {
                    return Optional.of(new BlockPos(x + dx, 0, z + dz));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Tells whether a column would hold crust or lake ore, judged without the generated chunk.
     *
     * @param field the field rule
     * @param seed world seed
     * @param probe terrain source
     * @param x world X
     * @param z world Z
     * @return true if the column holds ore whether it lies dry or under shallow water
     */
    private static boolean hit(BogField field, long seed, TerrainProbe probe, int x, int z) {
        if (!field.possible(seed, x, z)) {
            return false;
        }
        int ground = probe.terrainHeight(x, z);
        int water = Math.max(0, probe.seaLevel() - ground);
        Site site = probe.biome(x, ground, z).map(biome -> Site.of(ground, probe.seaLevel(), water, biome))
                .orElseGet(() -> new Site(ground, probe.seaLevel(), water, probe.climate(x, z), false, false, false));
        return field.crust(seed, x, z, site).isPresent() || field.lakeBed(seed, x, z, site);
    }
}
