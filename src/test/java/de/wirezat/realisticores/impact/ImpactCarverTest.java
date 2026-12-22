package de.wirezat.realisticores.impact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.IntBinaryOperator;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ImpactCarverTest {
    private static final long SEED = 5L;
    private static final int GROUND = 90;
    private static final int SOIL = 3;
    private static final TerrainProbe LAND = TestBiomes.probe(63, (x, z) -> GROUND, (x, z) -> Biomes.PLAINS);
    private static final TerrainProbe SEA = TestBiomes.probe(63, (x, z) -> GROUND, (x, z) -> Biomes.OCEAN);

    @BeforeAll
    static void bindTags() {
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                BlockTags.BASE_STONE_OVERWORLD, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE)),
                BlockTags.DIRT, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.DIRT),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.GRASS_BLOCK)),
                ImpactCarver.REPLACEABLE, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.DIRT),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.GRASS_BLOCK),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.TERRACOTTA))));
    }

    private static ImpactCarver carver(Predicate<String> modLoaded) {
        List<ActiveMineral> minerals = TestOres.minerals(ImpactCrater.ID, modLoaded);
        return new ImpactCarver(ImpactParams.defaults(), new ImpactGenerator(ImpactParams.defaults()), minerals);
    }

    private static Impact find(ImpactSize size, ImpactAngle angle) {
        return new ImpactGenerator(ImpactParams.defaults()).near(SEED, 0, 0, 60000).stream()
                .filter(i -> i.size() == size && i.angle() == angle).findFirst().orElseThrow();
    }

    private static ProtoChunk chunk(ChunkPos pos) {
        return chunk(pos, (x, z) -> GROUND);
    }

    private static ProtoChunk chunk(ChunkPos pos, IntBinaryOperator height) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384),
                TestBiomes.REGISTRY, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                int ground = height.applyAsInt(x, z);
                for (int y = 0; y <= ground; y++) {
                    Block b = y == ground ? Blocks.GRASS_BLOCK : y > ground - SOIL ? Blocks.DIRT : Blocks.STONE;
                    chunk.setBlockState(block.set(x, y, z), b.defaultBlockState(), false);
                }
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return chunk;
    }

    private static List<ProtoChunk> carveAll(ImpactCarver carver, Impact impact, TerrainProbe probe) {
        return carveAll(carver, impact, probe, (x, z) -> GROUND);
    }

    private static List<ProtoChunk> carveAll(ImpactCarver carver, Impact impact, TerrainProbe probe,
            IntBinaryOperator height) {
        int reach = impact.diameter() / 2 + 8;
        List<ProtoChunk> chunks = new ArrayList<>();
        for (int cx = (impact.x() - reach) >> 4; cx <= (impact.x() + reach) >> 4; cx++) {
            for (int cz = (impact.z() - reach) >> 4; cz <= (impact.z() + reach) >> 4; cz++) {
                ProtoChunk chunk = chunk(new ChunkPos(cx, cz), height);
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
            for (BlockPos b : BlockPos.betweenClosed(pos.getMinBlockX(), 0, pos.getMinBlockZ(), pos.getMaxBlockX(),
                    GROUND + 20, pos.getMaxBlockZ())) {
                if (chunk.getBlockState(b).is(block)) {
                    found.add(b.immutable());
                }
            }
        }
        return found;
    }

    @Test
    void craterWithoutModsHoldsOnlyMeteoricIron() {
        List<ProtoChunk> chunks = carveAll(carver(mod -> false), find(ImpactSize.LARGE, ImpactAngle.STEEP), LAND);
        assertTrue(find(chunks, ModBlocks.METEORITE.get()).size() > 100);
        assertTrue(find(chunks, ModBlocks.IMPACT_BRECCIA.get()).size() > 1000);
        for (Block fantasy : List.of(ModBlocks.METEORITE_UNOBTAINIUM_ORE.get(),
                ModBlocks.METEORITE_QUADRILLUM_ORE.get(), ModBlocks.MELT_GLASS_STARRITE_ORE.get(),
                ModBlocks.STREWN_STARRITE_ORE.get(), ModBlocks.STELLARITE_ORE.get(),
                ModBlocks.BRECCIA_ADAMANTITE_ORE.get())) {
            assertEquals(0, find(chunks, fantasy).size(), fantasy.toString());
        }
    }

    @Test
    void unobtainiumOnlyInLargeCraters() {
        ImpactCarver carver = carver(mod -> true);
        Block unobtainium = ModBlocks.METEORITE_UNOBTAINIUM_ORE.get();
        assertTrue(find(carveAll(carver, find(ImpactSize.LARGE, ImpactAngle.STEEP), LAND), unobtainium).size() > 5);
        for (ImpactAngle angle : ImpactAngle.values()) {
            List<ProtoChunk> small = carveAll(carver, find(ImpactSize.SMALL, angle), LAND);
            assertTrue(find(small, ModBlocks.METEORITE.get()).size() > 0, angle.name());
            assertEquals(0, find(small, unobtainium).size(), angle.name());
        }
    }

    @Test
    void stellariteOnlyInTheCentralPeak() {
        Impact impact = find(ImpactSize.LARGE, ImpactAngle.STEEP);
        List<BlockPos> stellarite = find(carveAll(carver(mod -> true), impact, LAND), ModBlocks.STELLARITE_ORE.get());
        assertTrue(stellarite.size() > 0);
        for (BlockPos pos : stellarite) {
            assertEquals(Optional.of(Zone.CENTRAL_PEAK), ImpactShape.zone(impact,
                    ImpactShape.meteorite(impact, (a, b) -> GROUND), pos.getX(), pos.getY(), pos.getZ(), GROUND),
                    pos.toString());
        }
    }

    @Test
    void shapeIsChunkIndependent() {
        Impact impact = find(ImpactSize.LARGE, ImpactAngle.OBLIQUE);
        ChunkPos pos = new ChunkPos(new BlockPos(impact.x() + impact.diameter() / 2 - 8, 0, impact.z()));
        ProtoChunk first = chunk(pos);
        ProtoChunk second = chunk(pos);
        carver(mod -> true).carve(first, SEED, LAND);
        ImpactCarver later = carver(mod -> true);
        later.carve(chunk(new ChunkPos(pos.x - 1, pos.z)), SEED, LAND);
        later.carve(second, SEED, LAND);
        ProtoChunk pristine = chunk(pos);
        int changed = 0;
        for (BlockPos block : BlockPos.betweenClosed(pos.getMinBlockX(), 0, pos.getMinBlockZ(), pos.getMaxBlockX(),
                GROUND + 20, pos.getMaxBlockZ())) {
            assertEquals(first.getBlockState(block), second.getBlockState(block), block.toString());
            changed += pristine.getBlockState(block).equals(first.getBlockState(block)) ? 0 : 1;
        }
        assertTrue(changed > 500, "changed blocks: " + changed);
    }

    private static IntBinaryOperator slope(Impact impact, int rise) {
        return (x, z) -> GROUND + rise * (x - impact.x());
    }

    private static TerrainProbe slopeProbe(IntBinaryOperator height) {
        return TestBiomes.probe(63, height::applyAsInt, (x, z) -> Biomes.PLAINS);
    }

    @Test
    void meteoriteIsNotShearedOnASlope() {
        Impact impact = find(ImpactSize.LARGE, ImpactAngle.STEEP);
        IntBinaryOperator height = slope(impact, 1);
        List<BlockPos> meteorite = find(carveAll(carver(mod -> false), impact, slopeProbe(height), height),
                ModBlocks.METEORITE.get());
        int low = meteorite.stream().filter(b -> b.getX() == impact.x() && b.getZ() == impact.z())
                .mapToInt(BlockPos::getY).min().orElseThrow();
        int high = meteorite.stream().filter(b -> b.getX() == impact.x() && b.getZ() == impact.z())
                .mapToInt(BlockPos::getY).max().orElseThrow();
        double centre = (low + high) / 2.0;
        double radius = (high - low) / 2.0;
        for (BlockPos b : meteorite) {
            double dx = b.getX() - impact.x();
            double dz = b.getZ() - impact.z();
            double dy = b.getY() - centre;
            assertTrue(dx * dx + dz * dz + dy * dy <= radius * radius, b.toString());
        }
    }

    @Test
    void noMeteoriteAboveTheNewFloorOnASlope() {
        Impact impact = new ImpactGenerator(ImpactParams.defaults()).near(SEED, 0, 0, 60000).stream()
                .filter(i -> i.size() == ImpactSize.SMALL && i.angle() == ImpactAngle.STEEP
                        && (i.seed() >>> 1 & 1) == 1 && i.diameter() <= 20)
                .findFirst().orElseThrow();
        IntBinaryOperator height = slope(impact, 6);
        List<BlockPos> meteorite = find(carveAll(carver(mod -> false), impact, slopeProbe(height), height),
                ModBlocks.METEORITE.get());
        assertTrue(meteorite.size() > 0);
        for (BlockPos b : meteorite) {
            int floor = ImpactShape.floor(impact, b.getX(), b.getZ(), height.applyAsInt(b.getX(), b.getZ()));
            assertTrue(b.getY() <= floor, b + " floor " + floor);
        }
    }

    @Test
    void noCraterInOceans() {
        Impact impact = find(ImpactSize.LARGE, ImpactAngle.STEEP);
        ImpactCarver carver = carver(mod -> true);
        for (ProtoChunk chunk : carveAll(carver, impact, SEA)) {
            assertEquals(0, find(List.of(chunk), ModBlocks.IMPACT_BRECCIA.get()).size());
        }
        assertTrue(carver.nearest(SEED, SEA, impact.x(), impact.z(), 20000).isEmpty());
        assertTrue(carver(mod -> true).nearest(SEED, LAND, impact.x(), impact.z(), 20000).isPresent());
    }

    private static ProtoChunk centreChunk(Impact impact, Block layer, int from) {
        ProtoChunk chunk = chunk(new ChunkPos(new BlockPos(impact.x(), 0, impact.z())));
        ChunkPos pos = chunk.getPos();
        for (BlockPos b : BlockPos.betweenClosed(pos.getMinBlockX(), from, pos.getMinBlockZ(), pos.getMaxBlockX(),
                GROUND, pos.getMaxBlockZ())) {
            chunk.setBlockState(b, layer.defaultBlockState(), false);
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return chunk;
    }

    @Test
    void nothingSolidStaysAboveTheBowl() {
        Impact impact = find(ImpactSize.LARGE, ImpactAngle.STEEP);
        ProtoChunk chunk = centreChunk(impact, Blocks.SANDSTONE, GROUND - 1);
        carver(mod -> true).carve(chunk, SEED, LAND);
        int floor = ImpactShape.floor(impact, impact.x(), impact.z(), GROUND);
        assertTrue(floor < GROUND - 5);
        for (int y = floor + 1; y <= GROUND + 20; y++) {
            assertTrue(chunk.getBlockState(new BlockPos(impact.x(), y, impact.z())).isAir(), "y " + y);
        }
    }

    @Test
    void craterRewritesTerracotta() {
        Impact impact = find(ImpactSize.LARGE, ImpactAngle.STEEP);
        ProtoChunk chunk = centreChunk(impact, Blocks.TERRACOTTA, 0);
        carver(mod -> false).carve(chunk, SEED, LAND);
        assertTrue(find(List.of(chunk), ModBlocks.METEORITE.get()).size() > 0);
        assertTrue(find(List.of(chunk), ModBlocks.IMPACT_BRECCIA.get()).size() > 0);
    }

    @Test
    void bowlUnderWaterStaysFlooded() {
        Impact impact = find(ImpactSize.LARGE, ImpactAngle.STEEP);
        ProtoChunk chunk = centreChunk(impact, Blocks.WATER, GROUND - 2);
        carver(mod -> true).carve(chunk, SEED, LAND);
        int floor = ImpactShape.floor(impact, impact.x(), impact.z(), GROUND - 3);
        for (int y = floor + 1; y <= GROUND; y++) {
            assertTrue(chunk.getBlockState(new BlockPos(impact.x(), y, impact.z())).is(Blocks.WATER), "y " + y);
        }
    }
}
