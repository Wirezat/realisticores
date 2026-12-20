package de.wirezat.realisticores.saltpan;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.beachplacer.BeachPlacer;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.DepositRegistry;
import de.wirezat.realisticores.ore.DepositSetup;
import de.wirezat.realisticores.ore.Deposits;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BiFunction;
import java.util.stream.Collectors;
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

class SaltPanCarverTest {
    private static final long SEED = 9L;
    private static final int SEA = 63;
    private static final int GROUND = 65;
    private static final SaltPanParams PARAMS = SaltPanParams.defaults();
    private static final TerrainProbe PROBE = TestBiomes.probe(SEA, (x, z) -> GROUND, (x, z) -> Biomes.DESERT);

    @BeforeAll
    static void bindTags() {
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                BlockTags.BASE_STONE_OVERWORLD, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE)),
                BlockTags.SAND, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.SAND))));
    }

    private static int slope(int x, int z) {
        return SEA + 1 + Math.floorMod(x / 9 + z / 13, 7);
    }

    private static ProtoChunk chunk(ChunkPos pos, BiFunction<Integer, Integer, Integer> height) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384),
                TestBiomes.REGISTRY, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                int ground = height.apply(x, z);
                for (int y = -64; y <= ground; y++) {
                    Block b = y > ground - 4 ? Blocks.SAND : Blocks.STONE;
                    chunk.setBlockState(block.set(x, y, z), b.defaultBlockState(), false);
                }
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return chunk;
    }

    private static ProtoChunk chunk(ChunkPos pos) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384),
                TestBiomes.REGISTRY, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = -64; y <= GROUND; y++) {
                    Block b = y > GROUND - 4 ? Blocks.SAND : Blocks.STONE;
                    chunk.setBlockState(block.set(x, y, z), b.defaultBlockState(), false);
                }
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return chunk;
    }

    private static SaltPanCarver carver(Set<String> off) {
        DepositRegistry registry = DepositRegistry.load();
        Set<String> ores = registry.deposits().get(SaltPan.ID).minerals().stream().map(m -> m.ore())
                .filter(ore -> !off.contains(ore)).collect(Collectors.toSet());
        List<ActiveMineral> minerals = DepositSetup.activeMinerals(registry.deposits().get(SaltPan.ID), registry,
                ores, Map.of());
        return new SaltPanCarver(PARAMS, new PanArea(PARAMS), minerals);
    }

    private static SaltPanCarver carver(boolean modLoaded) {
        return new SaltPanCarver(PARAMS, new PanArea(PARAMS), TestOres.minerals(SaltPan.ID, mod -> modLoaded));
    }

    private static int count(ProtoChunk chunk, int y, Block block) {
        int found = 0;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                found += chunk.getBlockState(new BlockPos(chunk.getPos().getMinBlockX() + x, y,
                        chunk.getPos().getMinBlockZ() + z)).is(block) ? 1 : 0;
            }
        }
        return found;
    }

    @Test
    void carverAndLocateAgreeOnEveryColumn() {
        TerrainProbe probe = TestBiomes.probe(SEA, SaltPanCarverTest::slope, (x, z) -> Biomes.DESERT);
        SaltPanCarver carver = carver(Set.of());
        SaltPanCarver locate = carver(Set.of());
        int crusts = 0;
        for (int cx = 0; cx < 4; cx++) {
            for (int cz = 0; cz < 4; cz++) {
                ProtoChunk chunk = chunk(new ChunkPos(cx, cz), SaltPanCarverTest::slope);
                carver.carve(chunk, SEED, probe, SEA);
                for (int x = cx * 16; x < cx * 16 + 16; x++) {
                    for (int z = cz * 16; z < cz * 16 + 16; z++) {
                        boolean crust = false;
                        for (int y = SEA - 2; y <= SEA + 12; y++) {
                            crust |= isCrust(chunk.getBlockState(new BlockPos(x, y, z)).getBlock());
                        }
                        crusts += crust ? 1 : 0;
                        assertEquals(SaltPan.crustAt(locate, SEED, probe, x, z), crust, x + " " + z);
                    }
                }
            }
        }
        assertTrue(crusts > 50, "crusts " + crusts);
    }

    private static boolean isCrust(Block block) {
        return block == ModBlocks.SALT_CRUST.get() || block == ModBlocks.LITHIUM_CRUST.get()
                || block == ModBlocks.NITRATINE_CRUST.get();
    }

    private static int dune(int x, int z) {
        return Math.floorMod(x, 16) >= 4 && Math.floorMod(x, 16) <= 6 && Math.floorMod(z, 16) >= 4
                && Math.floorMod(z, 16) <= 6 ? GROUND + 3 : GROUND;
    }

    @Test
    void duneIsCutDownAndPlantsGo() {
        TerrainProbe probe = TestBiomes.probe(SEA, SaltPanCarverTest::dune, (x, z) -> Biomes.DESERT);
        PanArea area = new PanArea(PARAMS);
        ChunkPos pos = null;
        for (int c = 0; pos == null; c++) {
            if (area.factor(SEED, probe, c * 16 + 5, 5) >= 1.0) {
                pos = new ChunkPos(c, 0);
            }
        }
        ProtoChunk chunk = chunk(pos, SaltPanCarverTest::dune);
        BlockPos top = new BlockPos(pos.getMinBlockX() + 5, GROUND + 3, pos.getMinBlockZ() + 5);
        chunk.setBlockState(top.above(), Blocks.DEAD_BUSH.defaultBlockState(), false);
        carver(Set.of()).carve(chunk, SEED, probe, SEA);
        assertTrue(isCrust(chunk.getBlockState(top.below(3)).getBlock()), chunk.getBlockState(top.below(3)).toString());
        for (int y = 0; y <= 3; y++) {
            assertTrue(chunk.getBlockState(top.above(y).below(2)).isAir(), "y " + y);
        }
    }

    @Test
    void readsSaltPan() {
        assertEquals(List.of("lithium_crust", "nitratine_crust", "salt_crust", "carmot"),
                DepositRegistry.load().deposits().get(SaltPan.ID).minerals().stream().map(m -> m.ore()).toList());
        assertEquals(List.of(SaltPan.INSTANCE, BeachPlacer.INSTANCE),
                Deposits.ALL.subList(Deposits.ALL.size() - 2, Deposits.ALL.size()));
    }

    @Test
    void crustOnTopGypsumBelow() {
        int crusts = 0;
        for (int cx = 0; cx < 4; cx++) {
            ProtoChunk chunk = chunk(new ChunkPos(cx, 0));
            carver(Set.of()).carve(chunk, SEED, PROBE, SEA);
            for (int x = 0; x < 16; x++) {
                for (int z = 0; z < 16; z++) {
                    BlockPos top = new BlockPos(cx * 16 + x, GROUND, z);
                    Block crust = chunk.getBlockState(top).getBlock();
                    if (isCrust(crust)) {
                        crusts++;
                        assertTrue(chunk.getBlockState(top.below()).is(ModBlocks.GYPSUM.get())
                                || chunk.getBlockState(top.below()).is(ModBlocks.GYPSUM_CARMOT_ORE.get()),
                                top.toString());
                    } else {
                        assertTrue(crust == Blocks.SAND, crust.toString());
                    }
                }
            }
        }
        assertTrue(crusts > 100, "crusts " + crusts);
    }

    @Test
    void carmotAppearsInTheGypsum() {
        SaltPanCarver carver = carver(true);
        int carmot = 0;
        for (int cx = 0; cx < 4; cx++) {
            ProtoChunk chunk = chunk(new ChunkPos(cx, 0));
            carver.carve(chunk, SEED, PROBE, SEA);
            for (int y = GROUND - 8; y < GROUND; y++) {
                carmot += count(chunk, y, ModBlocks.GYPSUM_CARMOT_ORE.get());
            }
        }
        assertTrue(carmot > 0);
    }

    @Test
    void missingModLeavesTheGypsum() {
        SaltPanCarver on = carver(true);
        SaltPanCarver off = carver(false);
        for (int cx = 0; cx < 4; cx++) {
            ProtoChunk withMod = chunk(new ChunkPos(cx, 0));
            ProtoChunk without = chunk(new ChunkPos(cx, 0));
            on.carve(withMod, SEED, PROBE, SEA);
            off.carve(without, SEED, PROBE, SEA);
            for (int y = GROUND - 8; y < GROUND; y++) {
                assertEquals(0, count(without, y, ModBlocks.GYPSUM_CARMOT_ORE.get()));
                assertEquals(count(withMod, y, ModBlocks.GYPSUM_CARMOT_ORE.get())
                        + count(withMod, y, ModBlocks.GYPSUM.get()), count(without, y, ModBlocks.GYPSUM.get()));
            }
        }
    }

    @Test
    void switchedOffCrustLeavesSand() {
        for (int cx = 0; cx < 4; cx++) {
            ProtoChunk chunk = chunk(new ChunkPos(cx, 0));
            carver(Set.of("salt_crust")).carve(chunk, SEED, PROBE, SEA);
            assertEquals(0, count(chunk, GROUND, ModBlocks.SALT_CRUST.get()));
        }
    }

    @Test
    void stopsAtWaterAndForeignBlocks() {
        ProtoChunk chunk = chunk(new ChunkPos(0, 0));
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                chunk.setBlockState(new BlockPos(x, GROUND, z), Blocks.GLASS.defaultBlockState(), false);
            }
        }
        carver(Set.of()).carve(chunk, SEED, PROBE, SEA);
        assertEquals(256, count(chunk, GROUND, Blocks.GLASS));
        assertEquals(0, count(chunk, GROUND - 1, ModBlocks.GYPSUM.get()));
    }
}
