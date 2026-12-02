package de.wirezat.realisticores.beachplacer;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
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

class BeachPlacerCarverTest {
    private static final long SEED = 7L;
    private static final int SEA = 63;
    private static final int GROUND = SEA + 1;
    private static final int SAND_FROM = GROUND - 6;
    private static final TerrainProbe PROBE = TestBiomes.probe(SEA, (x, z) -> {
        throw new AssertionError("terrain height queried");
    }, (x, z) -> x < 0 ? Biomes.OCEAN : x < 40 ? Biomes.BEACH : Biomes.PLAINS);

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.BLOCK.bindTags(Map.of(BeachPlacerCarver.HOSTS,
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.SAND))));
    }

    private static ProtoChunk chunk(ChunkPos pos, Block top) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384),
                TestBiomes.REGISTRY, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = 40; y < SAND_FROM; y++) {
                    chunk.setBlockState(block.set(x, y, z), Blocks.STONE.defaultBlockState(), false);
                }
                for (int y = SAND_FROM; y <= GROUND; y++) {
                    chunk.setBlockState(block.set(x, y, z), (y == GROUND ? top : Blocks.SAND).defaultBlockState(),
                            false);
                }
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return chunk;
    }

    private static int heavy(ProtoChunk chunk) {
        int count = 0;
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        ChunkPos pos = chunk.getPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = SAND_FROM; y <= GROUND; y++) {
                    if (chunk.getBlockState(block.set(x, y, z)).is(ModBlocks.HEAVY_MINERAL_SAND.get())) {
                        count++;
                    }
                }
            }
        }
        return count;
    }

    private static ChunkPos layeredChunk() {
        for (int cz = 0; cz < 2000; cz++) {
            ChunkPos pos = new ChunkPos(0, cz);
            if (heavy(carve(new BeachPlacerCarver(BeachPlacerParams.defaults()), pos, Blocks.SAND)) > 20) {
                return pos;
            }
        }
        throw new AssertionError("no layered chunk");
    }

    private static ProtoChunk carve(BeachPlacerCarver carver, ChunkPos pos, Block top) {
        ProtoChunk chunk = chunk(pos, top);
        carver.carve(chunk, SEED, PROBE, SEA);
        return chunk;
    }

    private static int[] blocks(ProtoChunk chunk) {
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        ChunkPos pos = chunk.getPos();
        int[] ids = new int[16 * 16 * (GROUND - SAND_FROM + 1)];
        int n = 0;
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = SAND_FROM; y <= GROUND; y++) {
                    ids[n++] = Block.getId(chunk.getBlockState(block.set(x, y, z)));
                }
            }
        }
        return ids;
    }

    @Test
    void layersDoNotDependOnTheChunkCarvedBefore() {
        ChunkPos pos = layeredChunk();
        BeachPlacerCarver fresh = new BeachPlacerCarver(BeachPlacerParams.defaults());
        BeachPlacerCarver warm = new BeachPlacerCarver(BeachPlacerParams.defaults());
        carve(warm, new ChunkPos(pos.x + 1, pos.z), Blocks.SAND);
        carve(warm, new ChunkPos(pos.x, pos.z + 1), Blocks.SAND);
        assertArrayEquals(blocks(carve(fresh, pos, Blocks.SAND)), blocks(carve(warm, pos, Blocks.SAND)));
    }

    @Test
    void onlySandHostsTakeLayers() {
        ChunkPos pos = layeredChunk();
        BeachPlacerCarver carver = new BeachPlacerCarver(BeachPlacerParams.defaults());
        assertEquals(0, heavy(carve(carver, pos, Blocks.GRASS_BLOCK)));
        assertEquals(0, heavy(carve(carver, pos, Blocks.SANDSTONE)));
    }

    @Test
    void generatesOnlyWhileAnOreIsOn() {
        ActiveMineral off = new ActiveMineral("zircon", List.of("SWASH"), 0.1, false, "minecraft:sand", false,
                Map.of());
        ActiveMineral on = new ActiveMineral("monazite", List.of("SWASH"), 0.02, false,
                "realisticores:heavy_mineral_sand", true, Map.of());
        assertFalse(BeachPlacer.generates(List.of(off)));
        assertTrue(BeachPlacer.generates(List.of(off, on)));
    }
}
