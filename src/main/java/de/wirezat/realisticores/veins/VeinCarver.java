package de.wirezat.realisticores.veins;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.MineralRoll;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.VeinBody;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** Writes the ore vein districts into a chunk: andesite cover, bleaching, veins with their ores and sinter. */
public final class VeinCarver {
    private static final Map<String, Map<Zone, Double>> ZONE_FACTORS = Map.of(
            "cinnabar", Map.of(Zone.SINTER, 0.6, Zone.BLEACHED, 0.2),
            "silver", Map.of(Zone.VEIN_DEEP, 0.4));
    private static final Set<String> DEEPENING = Set.of("truesilver");
    private static final double DEEPENING_SPAN = 40.0;
    private static final double DEEPENING_MAX = 2.0;

    private VeinCarver() {
    }

    /**
     * An ore of a zone with its resolved block.
     *
     * @param mineral the ore and its share
     * @param block the block it places
     */
    record OreBlock(ActiveMineral mineral, BlockState block) {
    }

    /**
     * Writes every district that reaches the chunk; below the terrain only base overworld stone is replaced.
     *
     * @param chunk the chunk after its surface is built
     * @param seed world seed
     * @param probe reader for the original terrain
     */
    public static void carve(ChunkAccess chunk, long seed, TerrainProbe probe) {
        ChunkPos chunkPos = chunk.getPos();
        int minX = chunkPos.getMinBlockX();
        int minZ = chunkPos.getMinBlockZ();
        DistrictGenerator generator = Veins.generator();
        List<District> districts = generator.districtsNear(seed, probe, minX, minZ, minX + 15, minZ + 15);
        if (districts.isEmpty()) {
            return;
        }
        VeinShape shape = Veins.shape();
        Map<Zone, List<OreBlock>> ores = oreBlocks(OreConfig.resolved().minerals(OreVeins.ID));
        int reach = generator.reach();
        int bottomY = Math.max(chunk.getMinBuildHeight(), Veins.params().veinEnd().min() - (int) VeinBody.FRAY - 1);
        int[] floor = new int[256];
        boolean[] wet = new boolean[256];
        ChunkColumns.forEach(chunkPos, (localX, localZ, x, z) -> {
            floor[localX * 16 + localZ] = Math.min(chunk.getMaxBuildHeight() - 1,
                    chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ));
            wet[localX * 16 + localZ] = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, localX, localZ)
                    > floor[localX * 16 + localZ];
            return false;
        });
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (District district : districts) {
            ChunkColumns.forEach(chunkPos, (localX, localZ, x, z) -> {
                double dx = x - district.x();
                double dz = z - district.z();
                if (dx * dx + dz * dz > (double) reach * reach) {
                    return false;
                }
                int surfaceY = floor[localX * 16 + localZ];
                VeinShape.Column column = shape.column(district, seed, x, z, surfaceY);
                int fromY = column.veins().isEmpty() ? Math.max(bottomY, surfaceY - (int) column.cover()) : bottomY;
                boolean changed = false;
                for (int y = fromY; y <= surfaceY; y++) {
                    if (!chunk.getBlockState(pos.set(x, y, z)).is(BlockTags.BASE_STONE_OVERWORLD)) {
                        continue;
                    }
                    Optional<VeinShape.Part> part = shape.partAt(column, x, y, z);
                    if (part.isPresent()) {
                        Zone zone = part.get().zone();
                        BlockState ore = ore(seed, district, ores.get(zone), zone, part.get().shoot(),
                                surfaceY - y, x, y, z);
                        chunk.setBlockState(pos, ore != null ? ore : rock(zone), false);
                        changed = true;
                    }
                }
                Sinter sinter = new Sinter(chunk, shape, district, seed, ores.get(Zone.SINTER), floor, wet);
                return sinter.lay(localX, localZ, x, z) || changed;
            });
        }
    }

    /**
     * Gives how deep a spring basin may be in a column: only inside the chunk with all four neighbours reaching at
     * least as high, so the water cannot run off.
     *
     * @param floor height of the top solid block per column before carving, index {@code localX * 16 + localZ}
     * @param planned basin depth the shape asks for
     * @param localX X within the chunk
     * @param localZ Z within the chunk
     * @return the planned depth if the basin is held on every side, else 0
     */
    static int basinWater(int[] floor, int planned, int localX, int localZ) {
        if (planned <= 0 || localX < 1 || localX > 14 || localZ < 1 || localZ > 14) {
            return 0;
        }
        int own = floor[localX * 16 + localZ];
        boolean held = floor[(localX + 1) * 16 + localZ] >= own && floor[(localX - 1) * 16 + localZ] >= own
                && floor[localX * 16 + localZ + 1] >= own && floor[localX * 16 + localZ - 1] >= own;
        return held ? planned : 0;
    }

    /**
     * Lays the sinter terrace and its spring basins of one district, deciding from the terrain before carving.
     *
     * @param chunk the chunk
     * @param shape shape model
     * @param district the district
     * @param seed world seed
     * @param ores ore blocks of the sinter
     * @param floor height of the top solid block per column before carving
     * @param wet whether water stood on each column before carving
     */
    private record Sinter(ChunkAccess chunk, VeinShape shape, District district, long seed, List<OreBlock> ores,
            int[] floor, boolean[] wet) {
        /**
         * Lays the terrace into a column; nothing where water stands on it or on a neighbour in the chunk.
         *
         * @param localX X within the chunk
         * @param localZ Z within the chunk
         * @param x world X
         * @param z world Z
         * @return true if the column was changed
         */
        boolean lay(int localX, int localZ, int x, int z) {
            VeinShape.Surface surface = shape.surface(district, seed, x, z);
            if (!surface.sinter() || nearWater(localX, localZ)) {
                return false;
            }
            int surfaceY = floor[localX * 16 + localZ];
            BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, surfaceY, z);
            int rockDepth = 0;
            int y = surfaceY;
            for (; y > chunk.getMinBuildHeight(); y--) {
                BlockState state = chunk.getBlockState(pos.setY(y));
                if (!VeinShape.sinterHost(state, rockDepth)) {
                    break;
                }
                rockDepth += state.is(BlockTags.BASE_STONE_OVERWORLD) ? 1 : 0;
                chunk.setBlockState(pos, sinterBlock(seed, district, ores, x, y, z), false);
            }
            if (y == surfaceY) {
                return false;
            }
            int water = Math.min(basinWater(floor, surface.water(), localX, localZ), surfaceY - y - 1);
            for (int k = 0; k < water; k++) {
                chunk.setBlockState(pos.setY(surfaceY - k), Blocks.WATER.defaultBlockState(), false);
            }
            if (water == 0 && rim(localX, localZ, x, z) && chunk.getBlockState(pos.setY(surfaceY + 1)).isAir()) {
                chunk.setBlockState(pos, ModBlocks.SINTER.get().defaultBlockState(), false);
            }
            return true;
        }

        /**
         * Tells whether a column is the raised edge of a basin that really holds water.
         *
         * @param localX X within the chunk
         * @param localZ Z within the chunk
         * @param x world X
         * @param z world Z
         * @return true next to a held basin
         */
        private boolean rim(int localX, int localZ, int x, int z) {
            int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            for (int[] side : sides) {
                int nx = localX + side[0];
                int nz = localZ + side[1];
                if (nx >= 0 && nx < 16 && nz >= 0 && nz < 16 && basinWater(floor,
                        shape.surface(district, seed, x + side[0], z + side[1]).water(), nx, nz) > 0) {
                    return true;
                }
            }
            return false;
        }

        /**
         * Tells whether water stands on a column or on one of its neighbours in the chunk.
         *
         * @param localX X within the chunk
         * @param localZ Z within the chunk
         * @return true at or next to water
         */
        private boolean nearWater(int localX, int localZ) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    int nx = localX + dx;
                    int nz = localZ + dz;
                    if (nx >= 0 && nx < 16 && nz >= 0 && nz < 16 && wet[nx * 16 + nz]) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    /**
     * Picks sinter or its cinnabar ore at a position.
     *
     * @param seed world seed
     * @param district the district
     * @param ores ore blocks of the sinter
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return the block
     */
    private static BlockState sinterBlock(long seed, District district, List<OreBlock> ores, int x, int y, int z) {
        BlockState ore = ore(seed, district, ores, Zone.SINTER, 1.0, 0, x, y, z);
        return ore != null ? ore : rock(Zone.SINTER);
    }

    /**
     * Picks the ore of a zone at a position, if any; each ore keeps its share although earlier ores take blocks.
     *
     * @param seed world seed
     * @param district the district, for its grade
     * @param ores ore blocks of the zone
     * @param zone the zone
     * @param shoot ore shoot factor at the position
     * @param depth blocks below the surface of the column
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return the ore block, null for plain rock
     */
    static BlockState ore(long seed, District district, List<OreBlock> ores, Zone zone, double shoot, int depth,
            int x, int y, int z) {
        double taken = 0.0;
        for (OreBlock ore : ores) {
            ActiveMineral mineral = ore.mineral();
            double share = mineral.fraction() * ZONE_FACTORS.getOrDefault(mineral.ore(), Map.of())
                    .getOrDefault(zone, 1.0) * (mineral.graded() ? district.grade() : 1.0) * shoot
                    * (DEEPENING.contains(mineral.ore()) ? deepening(depth) : 1.0);
            if (share <= 0.0) {
                continue;
            }
            if (MineralRoll.roll(seed, mineral.ore(), x, y, z) < Math.min(1.0, share / Math.max(1e-9, 1.0 - taken))) {
                return ore.block();
            }
            taken += share;
        }
        return null;
    }

    /**
     * Gives the factor on the share of ores that get richer with depth.
     *
     * @param depth blocks below the surface of the column
     * @return 0 at the boiling depth, rising linearly to 2 within 40 blocks below it, 2 further down
     */
    static double deepening(int depth) {
        return Math.clamp((depth - VeinShape.BOILING_DEPTH) / DEEPENING_SPAN * DEEPENING_MAX, 0.0, DEEPENING_MAX);
    }

    /**
     * Gives the rock of a zone.
     *
     * @param zone the zone
     * @return its rock block
     */
    private static BlockState rock(Zone zone) {
        return switch (zone) {
            case ANDESITE -> Blocks.ANDESITE.defaultBlockState();
            case BLEACHED -> ModBlocks.BLEACHED_ANDESITE.get().defaultBlockState();
            case SINTER -> ModBlocks.SINTER.get().defaultBlockState();
            case VEIN_TOP, VEIN_BOILING, VEIN_DEEP -> ModBlocks.VEIN_QUARTZ.get().defaultBlockState();
        };
    }

    /**
     * Resolves the ore blocks of every zone once per chunk.
     *
     * @param minerals minerals of the deposit
     * @return ore blocks per zone
     */
    static Map<Zone, List<OreBlock>> oreBlocks(List<ActiveMineral> minerals) {
        Map<Zone, List<OreBlock>> byZone = new EnumMap<>(Zone.class);
        for (Zone zone : Zone.values()) {
            List<OreBlock> list = new ArrayList<>();
            for (ActiveMineral mineral : minerals) {
                if (mineral.zones().contains(zone.name())) {
                    BlockIds.state(mineral.blockFor(zone.name()))
                            .ifPresent(state -> list.add(new OreBlock(mineral, state)));
                }
            }
            byZone.put(zone, list);
        }
        return byZone;
    }
}
