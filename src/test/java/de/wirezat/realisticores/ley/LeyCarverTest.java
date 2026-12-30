package de.wirezat.realisticores.ley;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.book.Site;
import de.wirezat.realisticores.impact.Impact;
import de.wirezat.realisticores.impact.ImpactCarver;
import de.wirezat.realisticores.impact.ImpactCrater;
import de.wirezat.realisticores.impact.ImpactGenerator;
import de.wirezat.realisticores.impact.ImpactParams;
import de.wirezat.realisticores.impact.ImpactSize;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class LeyCarverTest {
    private static final long SEED = 5L;
    private static final int GROUND = 90;
    private static final int SOIL = 3;
    private static final int ICE = 4;
    private static final int WATER = 4;
    private static final int TOP = GROUND + 10;
    private static final TerrainProbe LAND = TestBiomes.probe(63, (x, z) -> GROUND, (x, z) -> Biomes.PLAINS);
    private static final ImpactGenerator CRATERS = new ImpactGenerator(ImpactParams.defaults());
    private static final LeyParams PARAMS = LeyParams.defaults();
    private static final LeyLines LAYOUT = new LeyLines(CRATERS, PARAMS);
    private static final Impact CRATER = CRATERS.near(SEED, 0, 0, 60000).stream()
            .filter(impact -> impact.size() == ImpactSize.LARGE).findFirst().orElseThrow();
    private static final Cover GRASS = (x, z) -> Ground.GRASS;
    private static final Cover ICE_AWAY = (x, z) ->
            Math.hypot(x - CRATER.x(), z - CRATER.z()) > 20 ? Ground.ICE : Ground.GRASS;

    private enum Ground {
        GRASS,
        ICE,
        WATER,
        SHALE
    }

    private interface Cover extends BiFunction<Integer, Integer, Ground> {
    }

    @BeforeAll
    static void bindTags() {
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                BlockTags.BASE_STONE_OVERWORLD, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE)),
                BlockTags.DIRT, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.DIRT),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.GRASS_BLOCK)),
                BlockTags.SAND, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.SAND)),
                ImpactCarver.REPLACEABLE, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.DIRT),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.GRASS_BLOCK),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.SAND),
                        BuiltInRegistries.BLOCK.wrapAsHolder(ModBlocks.SHALE.get()))));
    }

    private static LeyCarver carver(Predicate<String> modLoaded) {
        return new LeyCarver(PARAMS, new LeyLines(CRATERS, PARAMS),
                new ImpactCarver(ImpactParams.defaults(), CRATERS, TestOres.minerals(ImpactCrater.ID, modLoaded)),
                TestOres.minerals(LeyLineDeposit.ID, modLoaded));
    }

    private static ProtoChunk chunk(ChunkPos pos, Cover cover) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384),
                TestBiomes.REGISTRY, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                Ground ground = cover.apply(x, z);
                for (int y = 0; y <= GROUND; y++) {
                    Block b = switch (ground) {
                        case WATER -> y > GROUND - WATER ? Blocks.WATER : y == GROUND - WATER ? Blocks.SAND
                                : Blocks.STONE;
                        case ICE -> y > GROUND - ICE ? Blocks.PACKED_ICE : y > GROUND - ICE - SOIL ? Blocks.DIRT
                                : Blocks.STONE;
                        case GRASS -> y == GROUND ? Blocks.GRASS_BLOCK : y > GROUND - SOIL ? Blocks.DIRT
                                : Blocks.STONE;
                        case SHALE -> ModBlocks.SHALE.get();
                    };
                    chunk.setBlockState(block.set(x, y, z), b.defaultBlockState(), false);
                }
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return chunk;
    }

    private static List<ProtoChunk> carveAround(LeyCarver carver, int x, int z, int radius, Cover cover) {
        return carveAround(carver, x, z, radius, cover, LAND);
    }

    private static List<ProtoChunk> carveAround(LeyCarver carver, int x, int z, int radius, Cover cover,
            TerrainProbe probe) {
        List<ProtoChunk> chunks = new ArrayList<>();
        for (int cx = (x - radius) >> 4; cx <= (x + radius) >> 4; cx++) {
            for (int cz = (z - radius) >> 4; cz <= (z + radius) >> 4; cz++) {
                ProtoChunk chunk = chunk(new ChunkPos(cx, cz), cover);
                carver.carve(chunk, SEED, probe);
                chunks.add(chunk);
            }
        }
        return chunks;
    }

    private static List<BlockPos> find(List<ProtoChunk> chunks, Block block) {
        List<BlockPos> found = new ArrayList<>();
        for (ProtoChunk chunk : chunks) {
            ChunkPos pos = chunk.getPos();
            for (BlockPos b : BlockPos.betweenClosed(pos.getMinBlockX(), -64, pos.getMinBlockZ(), pos.getMaxBlockX(),
                    TOP, pos.getMaxBlockZ())) {
                if (chunk.getBlockState(b).is(block)) {
                    found.add(b.immutable());
                }
            }
        }
        return found;
    }

    private static BlockState state(List<ProtoChunk> chunks, BlockPos pos) {
        ChunkPos at = new ChunkPos(pos);
        return chunks.stream().filter(chunk -> chunk.getPos().equals(at)).findFirst().orElseThrow()
                .getBlockState(pos);
    }

    private static int top(ProtoChunk chunk, BlockPos column) {
        int y = TOP;
        while (chunk.getBlockState(column.atY(y)).isAir()) {
            y--;
        }
        return y;
    }

    private static int[] along(LeyLine line, double distance) {
        double length = Math.hypot(line.x1() - line.x0(), line.z1() - line.z0());
        return new int[] {(int) (line.x0() + (line.x1() - line.x0()) * distance / length),
            (int) (line.z0() + (line.z1() - line.z0()) * distance / length)};
    }

    @Test
    void noModsNoLine() {
        List<ProtoChunk> carved = carveAround(carver(mod -> false), CRATER.x(), CRATER.z(), 32, GRASS);
        for (ProtoChunk chunk : carved) {
            ProtoChunk fresh = chunk(chunk.getPos(), GRASS);
            ChunkPos pos = chunk.getPos();
            for (BlockPos b : BlockPos.betweenClosed(pos.getMinBlockX(), -64, pos.getMinBlockZ(), pos.getMaxBlockX(),
                    TOP, pos.getMaxBlockZ())) {
                assertEquals(fresh.getBlockState(b), chunk.getBlockState(b), b.toShortString());
            }
        }
    }

    @Test
    void soulslikeAloneGivesLunarAndRift() {
        List<ProtoChunk> chunks = carveAround(carver("soulsweapons"::equals), CRATER.x(), CRATER.z(), 64, ICE_AWAY);
        assertTrue(find(chunks, ModBlocks.LEY_STONE.get()).size() > 100);
        assertTrue(find(chunks, ModBlocks.LUNAR_ORE.get()).size() > 0);
        assertTrue(find(chunks, ModBlocks.VERGLAS_CRUST.get()).size() > 0);
        for (Block absent : List.of(ModBlocks.LEY_RUNIC_STONE_ORE.get(), ModBlocks.LEY_ARCANE_CRYSTAL_ORE.get(),
                ModBlocks.LEY_RUNITE_ORE.get())) {
            assertEquals(0, find(chunks, absent).size(), absent.toString());
        }
    }

    @Test
    void lineRewritesHostRock() {
        int[] far = along(LAYOUT.of(CRATER).get(0), 1000);
        List<ProtoChunk> chunks = carveAround(carver(mod -> true), far[0], far[1], 24, (x, z) -> Ground.SHALE);
        assertTrue(find(chunks, ModBlocks.LEY_STONE.get()).size() > 0);
    }

    @Test
    void runiteOnlyNearNodesAndShallow() {
        LeyCarver carver = carver(mod -> true);
        int[] far = along(LAYOUT.of(CRATER).get(0), 2000);
        List<ProtoChunk> chunks = new ArrayList<>(carveAround(carver, CRATER.x(), CRATER.z(), 48, GRASS));
        chunks.addAll(carveAround(carver, far[0], far[1], 24, GRASS));
        List<BlockPos> runite = find(chunks, ModBlocks.LEY_RUNITE_ORE.get());
        List<LeyNode> nodes = LAYOUT.nodes(SEED, CRATER.x(), CRATER.z(), 3000, impact -> true);
        assertTrue(runite.size() > 0);
        for (BlockPos pos : runite) {
            assertTrue(pos.getY() >= GROUND - PARAMS.shallow(), pos.toShortString());
            assertTrue(nodes.stream().anyMatch(node -> Math.hypot(pos.getX() - node.x(), pos.getZ() - node.z())
                    <= PARAMS.nodeRadius() + 0.5), pos.toShortString());
        }
    }

    @Test
    void lunarOnlyUnderOpenSky() {
        Cover halfSea = (x, z) -> x < CRATER.x() ? Ground.WATER : Ground.GRASS;
        List<ProtoChunk> chunks = carveAround(carver(mod -> true), CRATER.x(), CRATER.z(), 32, halfSea);
        List<BlockPos> lunar = find(chunks, ModBlocks.LUNAR_ORE.get());
        assertTrue(lunar.size() > 0);
        for (BlockPos pos : lunar) {
            assertEquals(Ground.GRASS, halfSea.apply(pos.getX(), pos.getZ()), pos.toShortString());
            assertTrue(state(chunks, pos.above()).isAir(), pos.toShortString());
        }
    }

    @Test
    void circleStandsAroundEveryNode() {
        LeyNode centre = new LeyNode(CRATER.x(), CRATER.z(), true);
        LeyNode crossing = LAYOUT.nodes(SEED, CRATER.x(), CRATER.z(), 20000, impact -> true).stream()
                .filter(node -> !node.craterCentre()).findFirst().orElseThrow();
        LeyCarver carver = carver(mod -> true);
        for (LeyNode node : List.of(centre, crossing)) {
            List<BlockPos> stones = find(carveAround(carver, node.x(), node.z(), 24, GRASS),
                    ModBlocks.LEY_STONE.get()).stream().filter(pos -> pos.getY() > GROUND).toList();
            Set<Long> columns = stones.stream().map(pos -> ChunkPos.asLong(pos.getX(), pos.getZ()))
                    .collect(Collectors.toSet());
            assertTrue(columns.size() >= 8, node + " has " + columns.size());
            for (BlockPos pos : stones) {
                double distance = Math.hypot(pos.getX() - node.x(), pos.getZ() - node.z());
                assertTrue(distance >= 7.0 && distance <= 16.5, node + " " + pos.toShortString());
            }
        }
    }

    @Test
    void riftOnlyUnderIce() {
        List<ProtoChunk> chunks = carveAround(carver(mod -> true), CRATER.x(), CRATER.z(), 64, ICE_AWAY);
        List<BlockPos> verglas = find(chunks, ModBlocks.VERGLAS_CRUST.get());
        assertTrue(verglas.size() > 0);
        verglas.forEach(pos -> assertEquals(Ground.ICE, ICE_AWAY.apply(pos.getX(), pos.getZ()), pos.toShortString()));
        int iceAir = 0;
        for (BlockPos pos : find(chunks, Blocks.AIR)) {
            if (pos.getY() < GROUND && pos.getY() >= GROUND - 10) {
                assertEquals(Ground.ICE, ICE_AWAY.apply(pos.getX(), pos.getZ()), pos.toShortString());
                iceAir++;
            }
        }
        assertTrue(iceAir > 0);
    }

    @Test
    void bandRunsThroughItsCraterWithoutTouchingCraterOres() {
        ImpactCarver craters = new ImpactCarver(ImpactParams.defaults(), CRATERS,
                TestOres.minerals(ImpactCrater.ID, mod -> true));
        List<ProtoChunk> chunks = new ArrayList<>();
        for (int cx = (CRATER.x() - 48) >> 4; cx <= (CRATER.x() + 48) >> 4; cx++) {
            for (int cz = (CRATER.z() - 48) >> 4; cz <= (CRATER.z() + 48) >> 4; cz++) {
                ProtoChunk chunk = chunk(new ChunkPos(cx, cz), GRASS);
                craters.carve(chunk, SEED, LAND);
                chunks.add(chunk);
            }
        }
        List<Block> craterOres = List.of(ModBlocks.METEORITE.get(), ModBlocks.METEORITE_UNOBTAINIUM_ORE.get(),
                ModBlocks.METEORITE_QUADRILLUM_ORE.get(), ModBlocks.MELT_GLASS_STARRITE_ORE.get(),
                ModBlocks.STREWN_STARRITE_ORE.get(), ModBlocks.STELLARITE_ORE.get(),
                ModBlocks.BRECCIA_ADAMANTITE_ORE.get());
        Map<Block, List<BlockPos>> before = craterOres.stream().collect(Collectors.toMap(b -> b, b -> find(chunks, b)));
        LeyCarver carver = carver(mod -> true);
        chunks.forEach(chunk -> carver.carve(chunk, SEED, LAND));
        craterOres.forEach(b -> assertEquals(before.get(b), find(chunks, b), b.toString()));
        Set<Block> band = Set.of(ModBlocks.LEY_STONE.get(), ModBlocks.LEY_RUNIC_STONE_ORE.get(),
                ModBlocks.LEY_RUNITE_ORE.get(), ModBlocks.LUNAR_ORE.get());
        int floors = 0;
        for (BlockPos column : BlockPos.betweenClosed(CRATER.x() - 2, 0, CRATER.z() - 2, CRATER.x() + 2, 0,
                CRATER.z() + 2)) {
            ProtoChunk chunk = chunks.stream().filter(c -> c.getPos().equals(new ChunkPos(column))).findFirst()
                    .orElseThrow();
            floors += band.contains(chunk.getBlockState(column.atY(top(chunk, column))).getBlock()) ? 1 : 0;
        }
        assertTrue(floors > 0);
        for (StoneCircle.Stone stone : StoneCircle.stones(new LeyNode(CRATER.x(), CRATER.z(), true), SEED, PARAMS)) {
            BlockPos column = new BlockPos(stone.x(), 0, stone.z());
            ProtoChunk chunk = chunks.stream().filter(c -> c.getPos().equals(new ChunkPos(column))).findFirst()
                    .orElseThrow();
            int ground = top(chunk, column) - stone.height();
            assertTrue(!chunk.getBlockState(column.atY(ground)).isAir(), "floating " + stone);
        }
    }

    @Test
    void noRiftInIcebergsAtSea() {
        int[] far = along(LAYOUT.of(CRATER).get(0), 2000);
        TerrainProbe sea = TestBiomes.probe(63, (x, z) -> GROUND,
                (x, z) -> Math.hypot(x - far[0], z - far[1]) < 100 ? Biomes.OCEAN : Biomes.PLAINS);
        Cover ice = (x, z) -> Ground.ICE;
        List<ProtoChunk> chunks = carveAround(carver(mod -> true), far[0], far[1], 24, ice, sea);
        assertTrue(find(chunks, ModBlocks.LEY_STONE.get()).size() > 0);
        assertEquals(0, find(chunks, ModBlocks.VERGLAS_CRUST.get()).size());
        assertTrue(find(chunks, Blocks.AIR).stream()
                .noneMatch(pos -> pos.getY() <= GROUND && pos.getY() > GROUND - PARAMS.riftDepth().max() - 1));
    }

    @Test
    void stonesNeverStandOverARift() {
        Cover ice = (x, z) -> Ground.ICE;
        List<ProtoChunk> chunks = carveAround(carver(mod -> true), CRATER.x(), CRATER.z(), 24, ice);
        List<BlockPos> stones = find(chunks, ModBlocks.LEY_STONE.get()).stream()
                .filter(pos -> pos.getY() > GROUND).toList();
        assertTrue(stones.size() > 0);
        for (BlockPos pos : stones) {
            assertTrue(!state(chunks, pos.atY(GROUND)).isAir(), pos.toShortString());
        }
    }

    @Test
    void geodesAreHollowLinedAndSpaced() {
        LeyLine line = LAYOUT.of(CRATER).get(0);
        double length = Math.hypot(line.x1() - line.x0(), line.z1() - line.z0());
        List<LeyShape.Geode> geodes = LeyShape.geodes(line, SEED, PARAMS, (int) line.x0(), (int) line.z0(),
                (int) length + 1, LAND::terrainHeight);
        assertEquals((int) (length / PARAMS.geodeSpacing()), geodes.size());
        LeyCarver carver = carver(mod -> true);
        int r = PARAMS.geodeRadius();
        int shell = 0;
        int arcane = 0;
        for (LeyShape.Geode geode : geodes.subList(5, 9)) {
            assertTrue(geode.y() <= GROUND - PARAMS.riftDepth().max() - r - 1, geode.toString());
            List<ProtoChunk> chunks = carveAround(carver, geode.x(), geode.z(), r, GRASS);
            for (BlockPos pos : BlockPos.betweenClosed(geode.x() - r, geode.y() - r, geode.z() - r, geode.x() + r,
                    geode.y() + r, geode.z() + r)) {
                double d = Math.sqrt(pos.distSqr(new BlockPos(geode.x(), geode.y(), geode.z())));
                BlockState state = state(chunks, pos);
                if (d <= r - 1) {
                    assertTrue(state.isAir(), pos.toShortString());
                } else if (d <= r && !state.is(Blocks.STONE)) {
                    shell++;
                    arcane += state.is(ModBlocks.LEY_ARCANE_CRYSTAL_ORE.get()) ? 1 : 0;
                }
            }
        }
        double share = (double) arcane / shell;
        assertTrue(share > 0.3 && share < 0.7, "arcane share " + share);
    }

    @Test
    void runicIsThreeTimesAsCommonNearANode() {
        LeyCarver carver = carver(mod -> true);
        int[] far = along(LAYOUT.of(CRATER).get(0), 2000);
        double near = runicShare(carveAround(carver, CRATER.x(), CRATER.z(), 32, GRASS),
                pos -> Math.hypot(pos.getX() - CRATER.x(), pos.getZ() - CRATER.z()) <= PARAMS.runicRadius() - 2);
        double away = runicShare(carveAround(carver, far[0], far[1], 24, GRASS), pos -> true);
        assertTrue(near / away > 2.4 && near / away < 3.6, near + " vs " + away);
    }

    private static double runicShare(List<ProtoChunk> chunks, Predicate<BlockPos> where) {
        Predicate<BlockPos> deep = pos -> pos.getY() < GROUND - PARAMS.shallow() && where.test(pos);
        long runic = find(chunks, ModBlocks.LEY_RUNIC_STONE_ORE.get()).stream().filter(deep).count();
        long rock = find(chunks, ModBlocks.LEY_STONE.get()).stream().filter(deep).count();
        return (double) runic / (runic + rock);
    }

    @Test
    void oresAreRicherOnlyNearALineOfALandCrater() {
        LeyLine line = LAYOUT.of(CRATER).get(0);
        int[] on = along(line, 2000);
        double length = Math.hypot(line.x1() - line.x0(), line.z1() - line.z0());
        int offX = on[0] + (int) Math.round(-(line.z1() - line.z0()) / length * 30);
        int offZ = on[1] + (int) Math.round((line.x1() - line.x0()) / length * 30);
        TerrainProbe seaCrater = TestBiomes.probe(63, (x, z) -> GROUND,
                (x, z) -> Math.hypot(x - CRATER.x(), z - CRATER.z()) < 1000 ? Biomes.OCEAN : Biomes.PLAINS);
        assertTrue(carver(mod -> true).enriched(SEED, on[0], on[1], LAND));
        assertTrue(!carver(mod -> true).enriched(SEED, offX, offZ, LAND));
        assertTrue(!carver(mod -> true).enriched(SEED, on[0], on[1], seaCrater));
        assertTrue(!carver(mod -> false).enriched(SEED, on[0], on[1], LAND));
    }

    @Test
    void locateFindsTheNearestNode() {
        LeyCarver carver = carver(mod -> true);
        assertEquals(new LeyNode(CRATER.x(), CRATER.z(), true),
                carver.nearestNode(SEED, LAND, CRATER.x() + 5, CRATER.z() - 3, 1000).orElseThrow());
        assertTrue(carver(mod -> false).nearestNode(SEED, LAND, CRATER.x(), CRATER.z(), 1000).isEmpty());
    }

    @Test
    void bandIsChunkIndependent() {
        int[] at = along(LAYOUT.of(CRATER).get(0), 1500);
        ChunkPos a = new ChunkPos(at[0] >> 4, at[1] >> 4);
        ChunkPos b = new ChunkPos(a.x + 1, a.z);
        LeyCarver warm = carver(mod -> true);
        ProtoChunk neighbour = chunk(b, GRASS);
        warm.carve(neighbour, SEED, LAND);
        ProtoChunk warmA = chunk(a, GRASS);
        warm.carve(warmA, SEED, LAND);
        ProtoChunk coldA = chunk(a, GRASS);
        carver(mod -> true).carve(coldA, SEED, LAND);
        List<LeyLine> lines = LAYOUT.near(SEED, at[0], at[1], 64, impact -> true);
        int band = 0;
        for (ProtoChunk chunk : List.of(coldA, neighbour)) {
            ChunkPos pos = chunk.getPos();
            for (BlockPos p : BlockPos.betweenClosed(pos.getMinBlockX(), -64, pos.getMinBlockZ(), pos.getMaxBlockX(),
                    TOP, pos.getMaxBlockZ())) {
                if (chunk == coldA) {
                    assertEquals(coldA.getBlockState(p), warmA.getBlockState(p), p.toShortString());
                }
                if (p.getY() == 50) {
                    double distance = lines.stream().mapToDouble(line -> LeyShape.distance(line, p.getX(), p.getZ()))
                            .min().orElseThrow();
                    boolean inBand = !chunk.getBlockState(p).is(Blocks.STONE);
                    assertEquals(distance <= PARAMS.width() / 2, inBand, p.toShortString());
                    band += inBand ? 1 : 0;
                }
            }
        }
        assertTrue(band > 0);
    }

    @Test
    void linePointLiesOnALineOnLandAndAwayFromTheCrater() {
        LeyCarver carver = carver(mod -> true);
        int x = CRATER.x() + 50;
        int z = CRATER.z();
        BlockPos nearest = carver.nearestLinePoint(SEED, LAND, x, z, 40000).orElseThrow();
        TerrainProbe lake = TestBiomes.probe(63, (px, pz) ->
                Math.hypot(px - nearest.getX(), pz - nearest.getZ()) < 1000 ? 50 : GROUND, (px, pz) -> Biomes.PLAINS);
        TerrainProbe flooded = TestBiomes.probe(63, (px, pz) -> 50, (px, pz) -> Biomes.PLAINS);
        BlockPos ashore = carver.nearestLinePoint(SEED, lake, x, z, 40000).orElseThrow();
        assertTrue(lake.land(ashore.getX(), ashore.getZ()));
        assertEquals(nearest, carver.nearestLinePoint(SEED, flooded, x, z, 40000).orElseThrow());
        List<LeyLine> lines = LAYOUT.near(SEED, x, z, 40000, impact -> true);
        for (BlockPos pos : List.of(nearest, ashore)) {
            assertTrue(Math.hypot(pos.getX() - CRATER.x(), pos.getZ() - CRATER.z()) >= 499.0);
            assertTrue(lines.stream().anyMatch(line -> LeyShape.distance(line, pos.getX(), pos.getZ()) < 1.0));
        }
    }

    @Test
    void aLineBelongsToItsCraterAlongItsWholeLength() {
        LeyCarver carver = carver(mod -> true);
        for (LeyLine line : LAYOUT.of(CRATER)) {
            Site expected = new Site(CRATER.x(), CRATER.z(), (int) line.x1(), (int) line.z1(), false);
            for (double share : new double[] {0.1, 0.5, 0.9}) {
                int x = (int) (line.x0() + share * (line.x1() - line.x0()));
                int z = (int) (line.z0() + share * (line.z1() - line.z0()));
                assertEquals(Optional.of(expected), carver.site(SEED, LAND, x, z, 3000));
            }
        }
    }
}
