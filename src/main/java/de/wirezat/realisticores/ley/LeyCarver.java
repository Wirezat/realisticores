package de.wirezat.realisticores.ley;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.book.Site;
import de.wirezat.realisticores.impact.Impact;
import de.wirezat.realisticores.impact.ImpactCarver;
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
import java.util.function.Predicate;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** Writes the ley lines into a chunk: rock band, ores, geodes, stone circles and frost rifts. */
public final class LeyCarver {
    private static final int CHUNK_REACH = 12;
    private static final double ENRICH_RADIUS = 16.0;
    private static final int CACHE = 4096;
    private static final double CRATER_DISTANCE = 500.0;
    private static final int LAND_STEP = 64;
    private static final double RUNIC_NODE_FACTOR = 3.0;
    private static final String RUNIC = "runic_stone";
    private static final Set<Block> ICE = Set.of(Blocks.PACKED_ICE, Blocks.BLUE_ICE, Blocks.SNOW_BLOCK);

    private final LeyParams params;
    private final LeyLines layout;
    private final ImpactCarver craters;
    private final Map<Zone, List<OreBlock>> ores;
    private final boolean active;
    private final boolean frost;
    private final int margin;
    private final Memo<Long, List<LeyLine>> enriching = new Memo<>(CACHE);

    /**
     * An ore with its resolved block.
     *
     * @param mineral the mineral
     * @param block the block it places
     */
    private record OreBlock(ActiveMineral mineral, BlockState block) {
    }

    /**
     * What of the ley lines reaches one chunk.
     *
     * @param lines lines that pass within the margin
     * @param nodes nodes within the margin
     * @param geodes geodes of those lines
     * @param stones standing stones of those nodes
     * @param probe reader for the biomes
     */
    private record Near(List<LeyLine> lines, List<LeyNode> nodes, List<LeyShape.Geode> geodes,
            List<StoneCircle.Stone> stones, TerrainProbe probe) {
    }

    /**
     * Creates the carver.
     *
     * @param params line settings
     * @param layout source of the lines and nodes
     * @param craters the crater carver, which tells which craters exist
     * @param minerals minerals of the deposit
     */
    public LeyCarver(LeyParams params, LeyLines layout, ImpactCarver craters, List<ActiveMineral> minerals) {
        this.params = params;
        this.layout = layout;
        this.craters = craters;
        this.ores = oreBlocks(minerals);
        this.active = minerals.stream().anyMatch(ActiveMineral::enabled);
        this.frost = minerals.stream().anyMatch(m -> m.enabled() && m.zones().contains(Zone.RIFT_WALL.name()));
        this.margin = (int) Math.ceil(Math.max(Math.max(params.width() / 2.0, params.riftWidth().max() / 2.0 + 1.0),
                Math.max(params.runicRadius(), params.circleRadius().max() + 2.0))) + CHUNK_REACH;
    }

    /**
     * Writes every ley line that reaches a chunk; nothing while none of the deposit's ores is switched on.
     *
     * @param chunk the chunk after the craters are carved
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @return true if any block changed
     */
    public boolean carve(ChunkAccess chunk, long seed, TerrainProbe probe) {
        if (!active) {
            return false;
        }
        ChunkPos chunkPos = chunk.getPos();
        int cx = chunkPos.getMiddleBlockX();
        int cz = chunkPos.getMiddleBlockZ();
        List<LeyLine> all = layout.near(seed, cx, cz, margin, exists(probe));
        List<LeyLine> lines = all.stream().filter(line -> LeyShape.distance(line, cx, cz) <= margin).toList();
        if (lines.isEmpty()) {
            return false;
        }
        List<LeyNode> nodes = LeyLines.nodes(all).stream()
                .filter(node -> Math.hypot(node.x() - cx, node.z() - cz) <= margin).toList();
        List<LeyShape.Geode> geodes = new ArrayList<>();
        lines.forEach(line -> geodes.addAll(LeyShape.geodes(line, seed, params, cx, cz, margin,
                probe::terrainHeight)));
        List<StoneCircle.Stone> stones = new ArrayList<>();
        nodes.forEach(node -> stones.addAll(StoneCircle.stones(node, seed, params)));
        Near near = new Near(lines, nodes, geodes, stones, probe);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        return ChunkColumns.forEach(chunkPos, (localX, localZ, x, z) ->
                column(chunk, pos, seed, near, localX, localZ, x, z));
    }

    /**
     * Finds the node nearest to a position.
     *
     * @param seed world seed
     * @param probe reader for the biomes
     * @param x world X
     * @param z world Z
     * @param limit search radius in blocks
     * @return the node, empty if none lies within the radius or none of the deposit's ores is switched on
     */
    public Optional<LeyNode> nearestNode(long seed, TerrainProbe probe, int x, int z, int limit) {
        if (!active) {
            return Optional.empty();
        }
        return layout.nodes(seed, x, z, limit, exists(probe)).stream()
                .filter(node -> Math.abs(node.x() - x) <= limit && Math.abs(node.z() - z) <= limit)
                .min(Comparator.comparingDouble(node -> Math.hypot(node.x() - x, node.z() - z)));
    }

    /**
     * Finds the crater whose line passes nearest to a position.
     *
     * @param seed world seed
     * @param probe reader for the biomes
     * @param x world X
     * @param z world Z
     * @param limit search radius in blocks
     * @return the crater with the far end of the line as flag, empty if no line comes within the radius or none of
     *     the deposit's ores is switched on
     */
    public Optional<Site> site(long seed, TerrainProbe probe, int x, int z, int limit) {
        if (!active) {
            return Optional.empty();
        }
        return layout.near(seed, x, z, limit, exists(probe)).stream()
                .filter(line -> LeyShape.distance(line, x, z) <= limit)
                .min(Comparator.comparingDouble(line -> LeyShape.distance(line, x, z)))
                .map(line -> new Site((int) line.x0(), (int) line.z0(), (int) line.x1(), (int) line.z1(), false));
    }

    /**
     * Finds the nearest point on a ley line away from its crater, moved along the line, then to the next line, until
     * it lies on land.
     *
     * @param seed world seed
     * @param probe reader for the biomes and the terrain
     * @param x world X
     * @param z world Z
     * @param limit search radius in blocks
     * @return the point, Y has no meaning; the nearest one if none lies on land; empty if no line comes within the
     *     radius or none of the deposit's ores is switched on
     */
    public Optional<BlockPos> nearestLinePoint(long seed, TerrainProbe probe, int x, int z, int limit) {
        if (!active) {
            return Optional.empty();
        }
        List<LinePoint> points = layout.near(seed, x, z, limit, exists(probe)).stream()
                .map(line -> LinePoint.nearest(line, x, z))
                .filter(point -> point.distanceTo(x, z) <= limit)
                .sorted(Comparator.comparingDouble(point -> point.distanceTo(x, z))).toList();
        return points.stream().flatMap(LinePoint::outwards).map(LinePoint::pos)
                .filter(pos -> probe.land(pos.getX(), pos.getZ())).findFirst()
                .or(() -> points.stream().findFirst().map(LinePoint::pos));
    }

    /**
     * A point on a ley line.
     *
     * @param line the line
     * @param along distance from the crater centre in blocks
     */
    private record LinePoint(LeyLine line, double along) {
        /**
         * Gives the point of a line nearest to a position, at least 500 blocks from the crater centre.
         *
         * @param line the line
         * @param x world X
         * @param z world Z
         * @return the point
         */
        private static LinePoint nearest(LeyLine line, int x, int z) {
            double length = length(line);
            double along = ((x - line.x0()) * (line.x1() - line.x0()) + (z - line.z0()) * (line.z1() - line.z0()))
                    / length;
            return new LinePoint(line, Math.max(CRATER_DISTANCE, Math.min(along, length)));
        }

        private static double length(LeyLine line) {
            return Math.hypot(line.x1() - line.x0(), line.z1() - line.z0());
        }

        private double x() {
            return line.x0() + (line.x1() - line.x0()) * along / length(line);
        }

        private double z() {
            return line.z0() + (line.z1() - line.z0()) * along / length(line);
        }

        private double distanceTo(int px, int pz) {
            return Math.hypot(x() - px, z() - pz);
        }

        private BlockPos pos() {
            return BlockPos.containing(x(), 0, z());
        }

        /**
         * Lists this point and points on both sides of it, from near to far.
         *
         * @return points on the line that keep the distance from the crater centre
         */
        private Stream<LinePoint> outwards() {
            double length = length(line);
            return IntStream.rangeClosed(0, (int) (length / LAND_STEP))
                    .mapToObj(i -> Stream.of(along + i * LAND_STEP, along - i * LAND_STEP)).flatMap(sides -> sides)
                    .filter(at -> at >= CRATER_DISTANCE && at <= length)
                    .map(at -> new LinePoint(line, at));
        }
    }

    /**
     * Tells whether a column lies close enough to a ley line for the fantasy ores there to be richer.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param probe reader for the biomes of the world
     * @return true within the enrichment radius of a line of a land crater, false while none of the deposit's ores
     *     is switched on
     */
    public boolean enriched(long seed, int x, int z, TerrainProbe probe) {
        if (!active) {
            return false;
        }
        List<LeyLine> lines = enriching.get(ChunkPos.asLong(x >> 4, z >> 4), key -> {
            int cx = (x & ~15) + 8;
            int cz = (z & ~15) + 8;
            return layout.near(seed, cx, cz, (int) ENRICH_RADIUS + CHUNK_REACH, exists(probe)).stream()
                    .filter(line -> LeyShape.distance(line, cx, cz) <= ENRICH_RADIUS + CHUNK_REACH).toList();
        });
        return lines.stream().anyMatch(line -> LeyShape.distance(line, x, z) <= ENRICH_RADIUS);
    }

    /**
     * Tells which craters were carved.
     *
     * @param probe reader for the biomes
     * @return true for craters on land
     */
    private Predicate<Impact> exists(TerrainProbe probe) {
        return impact -> craters.onLand(impact, probe);
    }

    /**
     * Writes one column: band, frost rift and standing stones.
     *
     * @param chunk the chunk
     * @param pos reusable position
     * @param seed world seed
     * @param near what of the ley lines reaches the chunk
     * @param localX X inside the chunk
     * @param localZ Z inside the chunk
     * @param x world X
     * @param z world Z
     * @return true if any block changed
     */
    private boolean column(ChunkAccess chunk, BlockPos.MutableBlockPos pos, long seed, Near near, int localX,
            int localZ, int x, int z) {
        LeyLine nearest = null;
        double lineDistance = Double.MAX_VALUE;
        for (LeyLine line : near.lines()) {
            double d = LeyShape.distance(line, x, z);
            if (d < lineDistance) {
                lineDistance = d;
                nearest = line;
            }
        }
        double nodeDistance = near.nodes().stream().mapToDouble(node -> Math.hypot(node.x() - x, node.z() - z))
                .min().orElse(Double.MAX_VALUE);
        int ground = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ);
        boolean openSky = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, localX, localZ) == ground;
        boolean written = false;
        if (lineDistance <= params.width() / 2.0) {
            written = band(chunk, pos, seed, near.geodes(), x, z, ground, openSky, lineDistance, nodeDistance);
        }
        if (frost && nearest != null) {
            written |= rift(chunk, pos, seed, near.probe(), nearest, lineDistance, x, z, ground);
        }
        if (openSky && !chunk.getBlockState(pos.set(x, ground, z)).isAir()) {
            written |= stones(chunk, pos, seed, near.stones(), x, z, ground);
        }
        return written;
    }

    /**
     * Writes the rock band of one column, with its ores and geodes.
     *
     * @param chunk the chunk
     * @param pos reusable position
     * @param seed world seed
     * @param geodes geodes near the chunk
     * @param x world X
     * @param z world Z
     * @param ground Y of the top solid block of the column
     * @param openSky true if nothing lies on the top solid block
     * @param lineDistance distance to the nearest line in blocks
     * @param nodeDistance distance to the nearest node in blocks
     * @return true if any block changed
     */
    private boolean band(ChunkAccess chunk, BlockPos.MutableBlockPos pos, long seed, List<LeyShape.Geode> geodes,
            int x, int z, int ground, boolean openSky, double lineDistance, double nodeDistance) {
        double runic = nodeDistance <= params.runicRadius() ? RUNIC_NODE_FACTOR : 1.0;
        int r = params.geodeRadius();
        boolean written = false;
        for (int y = Math.max(chunk.getMinBuildHeight(), params.bottom()); y <= ground; y++) {
            Optional<Zone> zone = LeyShape.zone(lineDistance, nodeDistance, y, ground, openSky, params);
            if (zone.isEmpty() || !replaceable(chunk.getBlockState(pos.set(x, y, z)))) {
                continue;
            }
            int fy = y;
            double geode = geodes.stream().mapToDouble(g -> Math.sqrt((double) (g.x() - x) * (g.x() - x)
                    + (double) (g.y() - fy) * (g.y() - fy) + (double) (g.z() - z) * (g.z() - z)))
                    .min().orElse(Double.MAX_VALUE);
            BlockState block = geode <= r - 1 ? Blocks.AIR.defaultBlockState()
                    : block(seed, geode <= r ? Zone.GEODE : zone.get(), x, y, z, runic);
            chunk.setBlockState(pos, block, false);
            written = true;
        }
        return written;
    }

    /**
     * Cuts the frost rift of one column where the line runs under glacier ice on land: an open cleft lined with
     * verglas.
     *
     * @param chunk the chunk
     * @param pos reusable position
     * @param seed world seed
     * @param probe reader for the biomes
     * @param line the nearest line
     * @param lineDistance distance to that line in blocks
     * @param x world X
     * @param z world Z
     * @param ground Y of the top solid block of the column
     * @return true if any block changed
     */
    private boolean rift(ChunkAccess chunk, BlockPos.MutableBlockPos pos, long seed, TerrainProbe probe,
            LeyLine line, double lineDistance, int x, int z, int ground) {
        LeyShape.Rift rift = LeyShape.rift(line, seed, params);
        double half = rift.width() / 2.0;
        if (lineDistance > half + 1.0 || !ICE.contains(chunk.getBlockState(pos.set(x, ground, z)).getBlock())
                || probe.biome(x, ground, z).filter(biome -> biome.is(BiomeTags.IS_OCEAN)).isPresent()) {
            return false;
        }
        boolean open = lineDistance <= half;
        int floor = ground - rift.depth();
        boolean written = false;
        for (int y = floor; y <= ground; y++) {
            BlockState old = chunk.getBlockState(pos.set(x, y, z));
            if (open && y > floor) {
                if (!old.isAir() && old.getFluidState().isEmpty() && !old.is(Blocks.BEDROCK)) {
                    chunk.setBlockState(pos, Blocks.AIR.defaultBlockState(), false);
                    written = true;
                }
            } else if (replaceable(old) || ICE.contains(old.getBlock()) || old.is(ModBlocks.LEY_STONE.get())) {
                BlockState block = block(seed, Zone.RIFT_WALL, x, y, z, 1.0);
                if (block != null) {
                    chunk.setBlockState(pos, block, false);
                    written = true;
                }
            }
        }
        return written;
    }

    /**
     * Raises the standing stones that cover one column; the top block of each stone may be lunar ore.
     *
     * @param chunk the chunk
     * @param pos reusable position
     * @param seed world seed
     * @param stones standing stones near the chunk
     * @param x world X
     * @param z world Z
     * @param ground Y of the top solid block of the column
     * @return true if any block changed
     */
    private boolean stones(ChunkAccess chunk, BlockPos.MutableBlockPos pos, long seed,
            List<StoneCircle.Stone> stones, int x, int z, int ground) {
        boolean written = false;
        for (StoneCircle.Stone stone : stones) {
            if (x < stone.x() || x >= stone.x() + stone.size() || z < stone.z() || z >= stone.z() + stone.size()) {
                continue;
            }
            int top = ground + stone.height();
            for (int y = ground + 1; y <= top; y++) {
                if (chunk.getBlockState(pos.set(x, y, z)).isAir()) {
                    chunk.setBlockState(pos, y == top ? block(seed, Zone.NODE_SURFACE, x, y, z, 1.0)
                            : ModBlocks.LEY_STONE.get().defaultBlockState(), false);
                    written = true;
                }
            }
        }
        return written;
    }

    /**
     * Tells whether the band may change a block: what a crater may change and the plain rock of a crater.
     *
     * @param state the block
     * @return true for blocks the line rewrites
     */
    private static boolean replaceable(BlockState state) {
        return state.is(ImpactCarver.REPLACEABLE) || state.is(ModBlocks.IMPACT_BRECCIA.get())
                || state.is(ModBlocks.IMPACT_MELT_GLASS.get());
    }

    /**
     * Picks the block of one position: the first ore of its zone that hits, else the rock of the zone.
     *
     * @param seed world seed
     * @param zone zone of the position
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @param runic factor on the share of runic stone
     * @return ore or ley stone, null in a rift wall to keep the block that is there
     */
    private BlockState block(long seed, Zone zone, int x, int y, int z, double runic) {
        for (OreBlock ore : ores.get(zone)) {
            String id = ore.mineral().ore();
            double factor = RUNIC.equals(id) ? runic : 1.0;
            if (MineralRoll.atSource(seed, id, x, y, z) < ore.mineral().fractionFor(zone.name()) * factor) {
                return ore.block();
            }
        }
        return zone == Zone.RIFT_WALL ? null : ModBlocks.LEY_STONE.get().defaultBlockState();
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
