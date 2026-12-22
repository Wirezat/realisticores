package de.wirezat.realisticores.impact;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.MineralRoll;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** Writes the impact craters into a chunk: bowl, rim, central peak, breccia, melt glass, meteorite and ejecta. */
public final class ImpactCarver {
    public static final TagKey<Block> REPLACEABLE = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "impact_replaceable"));

    private static final int SKY = 100;
    private static final int RING = 8;
    private static final double RING_SHARE = 0.75;
    private static final double REACH = 4.5;
    private static final double DEPTH_SHARE = 0.3;
    private static final int DEPTH_MARGIN = 14;
    private static final int CACHE = 4096;
    private static final int CHUNK_REACH = 12;
    private static final Set<String> LARGE_ONLY = Set.of("unobtainium", "quadrillum");
    private static final Map<Zone, Double> ZONE_FACTORS = Map.of(Zone.STREWN, 1.0 / 15.0);

    private final ImpactGenerator generator;
    private final int reach;
    private final Map<Zone, List<OreBlock>> ores;
    private final Memo<Impact, Boolean> land = new Memo<>(CACHE);
    private final Memo<Impact, List<ImpactShape.Piece>> meteorites = new Memo<>(CACHE);

    /**
     * An ore with its resolved block.
     *
     * @param mineral the mineral
     * @param block the block it places
     */
    private record OreBlock(ActiveMineral mineral, BlockState block) {
    }

    /**
     * Creates the carver.
     *
     * @param params generation settings
     * @param generator source of the craters
     * @param minerals minerals of the deposit, each with its ore or replacement block
     */
    public ImpactCarver(ImpactParams params, ImpactGenerator generator, List<ActiveMineral> minerals) {
        this.generator = generator;
        this.reach = (int) Math.ceil(REACH * Math.max(params.small().diameter().max(),
                params.large().diameter().max()));
        this.ores = oreBlocks(minerals);
    }

    /**
     * Tells whether a crater lies on land: no ocean or river at its centre or on a ring outside its rim.
     *
     * @param impact the crater
     * @param probe reader for the biomes
     * @return true if the crater may be carved, cached per crater
     */
    public boolean onLand(Impact impact, TerrainProbe probe) {
        return land.get(impact, key -> {
            double ring = impact.diameter() * RING_SHARE;
            for (int i = 0; i <= RING; i++) {
                double angle = 2.0 * Math.PI * i / RING;
                double r = i == RING ? 0.0 : ring;
                int x = impact.x() + (int) Math.round(Math.cos(angle) * r);
                int z = impact.z() + (int) Math.round(Math.sin(angle) * r);
                if (probe.biome(x, probe.seaLevel() + SKY, z)
                        .filter(b -> b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_RIVER)).isPresent()) {
                    return false;
                }
            }
            return true;
        });
    }

    /**
     * Finds the land crater nearest to a position.
     *
     * @param seed world seed
     * @param probe reader for the biomes
     * @param x world X
     * @param z world Z
     * @param limit search radius in blocks
     * @return the crater, empty if none lies within the radius
     */
    public Optional<Impact> nearest(long seed, TerrainProbe probe, int x, int z, int limit) {
        return landNear(seed, probe, x - limit, z - limit, x + limit, z + limit).stream()
                .min(Comparator.comparingDouble(impact -> Math.hypot(impact.x() - x, impact.z() - z)));
    }

    /**
     * Lists the land craters whose centre lies in a rectangle.
     *
     * @param seed world seed
     * @param probe reader for the biomes
     * @param minX west edge in blocks
     * @param minZ north edge in blocks
     * @param maxX east edge in blocks
     * @param maxZ south edge in blocks
     * @return the craters on land
     */
    public List<Impact> landNear(long seed, TerrainProbe probe, int minX, int minZ, int maxX, int maxZ) {
        int half = Math.max(maxX - minX, maxZ - minZ) / 2 + 1;
        int x = Math.floorDiv(minX + maxX, 2);
        int z = Math.floorDiv(minZ + maxZ, 2);
        return generator.near(seed, x, z, half).stream().filter(impact -> impact.x() >= minX && impact.x() <= maxX
                && impact.z() >= minZ && impact.z() <= maxZ && onLand(impact, probe)).toList();
    }

    /**
     * Writes every land crater that reaches a chunk.
     *
     * @param chunk the chunk after its surface is built
     * @param seed world seed
     * @param probe reader for the biomes
     * @return true if any block changed
     */
    public boolean carve(ChunkAccess chunk, long seed, TerrainProbe probe) {
        ChunkPos chunkPos = chunk.getPos();
        List<Impact> impacts = new ArrayList<>(generator.near(seed, chunkPos.getMiddleBlockX(),
                chunkPos.getMiddleBlockZ(), reach + 8));
        impacts.removeIf(impact -> !onLand(impact, probe));
        boolean changed = false;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Impact impact : impacts) {
            if (Math.hypot(chunkPos.getMiddleBlockX() - impact.x(), chunkPos.getMiddleBlockZ() - impact.z())
                    > REACH * impact.diameter() + CHUNK_REACH) {
                continue;
            }
            List<ImpactShape.Piece> meteorite = meteorites.get(impact,
                    key -> ImpactShape.meteorite(impact, probe::terrainHeight));
            changed |= ChunkColumns.forEach(chunkPos, (localX, localZ, x, z) -> {
                int ground = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ);
                int surface = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, localX, localZ);
                return column(chunk, pos, seed, impact, meteorite, x, z, ground, surface);
            });
        }
        return changed;
    }

    /**
     * Writes one column of a crater relative to the column's own ground.
     *
     * @param chunk the chunk
     * @param pos reusable position
     * @param seed world seed
     * @param impact the crater
     * @param meteorite balls of the crater's meteorite
     * @param x world X
     * @param z world Z
     * @param ground Y of the top solid block of the column
     * @param surface Y of the top block of the column, water included
     * @return true if any block changed
     */
    private boolean column(ChunkAccess chunk, BlockPos.MutableBlockPos pos, long seed, Impact impact,
            List<ImpactShape.Piece> meteorite, int x, int z, int ground, int surface) {
        int top = ImpactShape.floor(impact, x, z, ground);
        BlockState fill = surface > ground && !chunk.getBlockState(pos.set(x, surface, z)).getFluidState().isEmpty()
                ? Blocks.WATER.defaultBlockState() : Blocks.AIR.defaultBlockState();
        boolean written = false;
        for (int y = top + 1; y <= ground; y++) {
            if (chunk.getBlockState(pos.set(x, y, z)).getFluidState().isEmpty()) {
                chunk.setBlockState(pos, fill, false);
                written = true;
            }
        }
        int low = Math.max(chunk.getMinBuildHeight(),
                ground - (int) Math.ceil(DEPTH_SHARE * impact.diameter()) - DEPTH_MARGIN);
        for (int y = low; y <= top; y++) {
            Optional<Zone> zone = ImpactShape.zone(impact, meteorite, x, y, z, ground);
            if (zone.isEmpty()) {
                continue;
            }
            BlockState old = chunk.getBlockState(pos.set(x, y, z));
            if (y > ground ? !old.isAir() : !old.is(REPLACEABLE)) {
                continue;
            }
            BlockState block = block(seed, impact, zone.get(), x, y, z);
            if (block != null) {
                chunk.setBlockState(pos, block, false);
                written = true;
            }
        }
        return written;
    }

    /**
     * Picks the block of one position: the first ore of its zone that hits, else the rock of the zone.
     *
     * @param seed world seed
     * @param impact the crater
     * @param zone zone of the position
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return ore or rock, null to keep the block that is there
     */
    private BlockState block(long seed, Impact impact, Zone zone, int x, int y, int z) {
        double factor = ZONE_FACTORS.getOrDefault(zone, 1.0);
        for (OreBlock ore : ores.get(zone)) {
            String id = ore.mineral().ore();
            if (LARGE_ONLY.contains(id) && impact.size() != ImpactSize.LARGE) {
                continue;
            }
            if (MineralRoll.atSource(seed, id, x, y, z) < ore.mineral().fractionFor(zone.name()) * factor) {
                return ore.block();
            }
        }
        return switch (zone) {
            case MELT_GLASS -> ModBlocks.IMPACT_MELT_GLASS.get().defaultBlockState();
            case STREWN, HOST -> null;
            default -> ModBlocks.IMPACT_BRECCIA.get().defaultBlockState();
        };
    }

    /**
     * Resolves the block of every mineral in each of its zones once.
     *
     * @param minerals minerals of the deposit
     * @return ore blocks by zone, in the order of the data file; minerals without a block are left out
     */
    private static Map<Zone, List<OreBlock>> oreBlocks(List<ActiveMineral> minerals) {
        Map<Zone, List<OreBlock>> byZone = new EnumMap<>(Zone.class);
        for (Zone zone : Zone.values()) {
            List<OreBlock> list = new ArrayList<>();
            for (ActiveMineral mineral : minerals) {
                if (mineral.zones().contains(zone.name())) {
                    BlockIds.state(mineral.blockFor(zone.name())).ifPresent(state ->
                            list.add(new OreBlock(mineral, state)));
                }
            }
            byZone.put(zone, list);
        }
        return byZone;
    }
}
