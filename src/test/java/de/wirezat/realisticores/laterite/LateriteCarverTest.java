package de.wirezat.realisticores.laterite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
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

class LateriteCarverTest {
    private static final long SEED = 42L;
    private static final int GROUND = 90;
    private static final String MOD = "realisticores:";
    private static final LateriteParams PARAMS = LateriteParams.defaults();
    private static final TerrainProbe PLATEAU = TestBiomes.probe(63, (x, z) -> GROUND, (x, z) -> Biomes.SAVANNA);

    @BeforeAll
    static void bindTags() {
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                BlockTags.BASE_STONE_OVERWORLD, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE),
                        BuiltInRegistries.BLOCK.wrapAsHolder(ModBlocks.SERPENTINITE.get()),
                        BuiltInRegistries.BLOCK.wrapAsHolder(ModBlocks.PERIDOTITE.get())),
                BlockTags.DIRT, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.DIRT),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.GRASS_BLOCK),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.COARSE_DIRT))));
    }

    private static ActiveMineral mineral(String ore, String zone, double fraction, String block) {
        return new ActiveMineral(ore, List.of(zone), fraction, false, block, true, Map.of());
    }

    private static List<ActiveMineral> minerals() {
        return new ArrayList<>(List.of(mineral("laterite_iron", "CRUST", 1.0, MOD + "laterite_iron_ore"),
                mineral("bauxite", "BAUXITE", 0.5, MOD + "bauxite_ore"),
                mineral("asbolane", "LIMONITE", 0.04, MOD + "asbolane_ore"),
                mineral("nickel_limonite", "LIMONITE", 1.0, MOD + "nickel_limonite_ore"),
                mineral("garnierite", "NICKEL_SAPROLITE", 0.08, MOD + "garnierite_ore")));
    }

    private static LateriteCarver carver(List<ActiveMineral> minerals, boolean overMassif) {
        return new LateriteCarver(PARAMS, minerals, new Plateau(PARAMS.plateau()),
                (seed, probe, x, z) -> overMassif);
    }

    private static ProtoChunk chunk(ChunkPos pos) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384),
                TestBiomes.REGISTRY, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = GROUND - 40; y <= GROUND; y++) {
                    Block b = y == GROUND ? Blocks.GRASS_BLOCK : y > GROUND - 4 ? Blocks.DIRT : Blocks.STONE;
                    chunk.setBlockState(block.set(x, y, z), b.defaultBlockState(), false);
                }
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return chunk;
    }

    private static int count(ProtoChunk chunk, Block block) {
        int n = 0;
        ChunkPos pos = chunk.getPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = GROUND - 40; y <= GROUND; y++) {
                    n += chunk.getBlockState(new BlockPos(x, y, z)).is(block) ? 1 : 0;
                }
            }
        }
        return n;
    }

    private static Block at(ProtoChunk chunk, int x, int y, int z) {
        return chunk.getBlockState(new BlockPos(x, y, z)).getBlock();
    }

    private static List<ActiveMineral> withPrometheum() {
        List<ActiveMineral> minerals = minerals();
        minerals.add(mineral("prometheum", "ROOT_SOIL", 0.03, MOD + "prometheum_root_soil"));
        return minerals;
    }

    private static TerrainProbe plateau(ResourceKey<Biome> biome) {
        return TestBiomes.probe(63, (x, z) -> GROUND, (x, z) -> biome);
    }

    @Test
    void rootSoilOnlyUnderJungle() {
        ProtoChunk savanna = chunk(new ChunkPos(4, 4));
        carver(withPrometheum(), false).carve(savanna, SEED, PLATEAU);
        assertEquals(0, count(savanna, ModBlocks.PROMETHEUM_ROOT_SOIL.get()));
        ProtoChunk jungle = chunk(new ChunkPos(4, 4));
        carver(withPrometheum(), false).carve(jungle, SEED, plateau(Biomes.JUNGLE));
        assertTrue(count(jungle, ModBlocks.PROMETHEUM_ROOT_SOIL.get()) > 0);
    }

    @Test
    void rootSoilStaysAboveTheCrust() {
        LateriteField field = new LateriteField(PARAMS);
        ProtoChunk chunk = chunk(new ChunkPos(4, 4));
        carver(withPrometheum(), false).carve(chunk, SEED, plateau(Biomes.JUNGLE));
        for (int x = 64; x < 80; x++) {
            for (int z = 64; z < 80; z++) {
                Profile p = field.profile(SEED, x, z, new Column(GROUND, false, 1.0, false)).orElseThrow();
                for (int y = GROUND - 40; y <= GROUND; y++) {
                    if (at(chunk, x, y, z) == ModBlocks.PROMETHEUM_ROOT_SOIL.get()) {
                        assertTrue(y > p.crustTop() && y < GROUND, "y " + y + " in " + p);
                    }
                }
            }
        }
    }

    @Test
    void zonesInOrderUnderSoil() {
        LateriteField field = new LateriteField(PARAMS);
        ProtoChunk chunk = chunk(new ChunkPos(10, 10));
        carver(minerals(), false).carve(chunk, SEED, PLATEAU);
        for (int x = 160; x < 176; x++) {
            Profile p = field.profile(SEED, x, 165, new Column(GROUND, false, 1.0, false)).orElseThrow();
            for (int y = p.saproliteBottom(); y <= GROUND; y++) {
                Block b = at(chunk, x, y, 165);
                Block expected = y == p.saproliteBottom() ? Blocks.STONE
                        : y > p.crustTop() ? (y == GROUND ? ModBlocks.LATERITE_GRASS_BLOCK.get()
                                : ModBlocks.LATERITE_DIRT.get())
                        : y >= p.crustBottom() ? ModBlocks.LATERITE_IRON_ORE.get()
                        : y > p.mottledBottom() ? ModBlocks.MOTTLED_CLAY.get() : ModBlocks.SAPROLITE.get();
                if (b != ModBlocks.BAUXITE_ORE.get() || !p.lens() || y <= p.oreBottom()) {
                    assertEquals(expected, b, "y " + y + " in " + p);
                }
            }
        }
    }

    @Test
    void crustFollowsItsShare() {
        LateriteField field = new LateriteField(PARAMS);
        List<ActiveMineral> minerals = minerals();
        minerals.set(0, mineral("laterite_iron", "CRUST", 0.05, MOD + "laterite_iron_ore"));
        LateriteCarver carver = carver(minerals, false);
        int crust = 0;
        int ore = 0;
        for (int c = 0; c < 10; c++) {
            ProtoChunk chunk = chunk(new ChunkPos(c * 7, c * 3));
            carver.carve(chunk, SEED, PLATEAU);
            ChunkPos pos = chunk.getPos();
            for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
                for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                    Profile p = field.profile(SEED, x, z, new Column(GROUND, false, 1.0, false)).orElseThrow();
                    for (int y = p.crustBottom(); y <= p.crustTop(); y++) {
                        Block b = at(chunk, x, y, z);
                        assertTrue(b == ModBlocks.LATERITE_IRON_ORE.get() || b == Blocks.COARSE_DIRT, "y " + y);
                        crust++;
                        ore += b == ModBlocks.LATERITE_IRON_ORE.get() ? 1 : 0;
                    }
                }
            }
        }
        assertEquals(0.05, ore / (double) crust, 0.015);
    }

    @Test
    void bauxiteOnlyInLenses() {
        LateriteField field = new LateriteField(PARAMS);
        LateriteCarver carver = carver(minerals(), false);
        Random random = new Random(3);
        int lensOre = 0;
        int lensBauxite = 0;
        int outsideBauxite = 0;
        for (int c = 0; c < 40; c++) {
            ProtoChunk chunk = chunk(new ChunkPos(random.nextInt(20000) - 10000, random.nextInt(20000) - 10000));
            carver.carve(chunk, SEED, PLATEAU);
            ChunkPos pos = chunk.getPos();
            for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
                for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                    Profile p = field.profile(SEED, x, z, new Column(GROUND, false, 1.0, false)).orElseThrow();
                    for (int y = p.oreBottom() + 1; y < p.crustBottom(); y++) {
                        boolean bauxite = at(chunk, x, y, z) == ModBlocks.BAUXITE_ORE.get();
                        if (p.lens()) {
                            lensOre++;
                            lensBauxite += bauxite ? 1 : 0;
                        } else {
                            outsideBauxite += bauxite ? 1 : 0;
                        }
                    }
                }
            }
        }
        assertTrue(lensOre > 1000, "lens ore zone blocks: " + lensOre);
        assertEquals(0.5, lensBauxite / (double) lensOre, 0.05);
        assertEquals(0, outsideBauxite);
    }

    @Test
    void nickelProfileOverMassif() {
        ProtoChunk chunk = chunk(new ChunkPos(3, 3));
        carver(minerals(), true).carve(chunk, SEED, PLATEAU);
        int limonite = count(chunk, ModBlocks.NICKEL_LIMONITE_ORE.get());
        int asbolane = count(chunk, ModBlocks.ASBOLANE_ORE.get());
        int saprolite = count(chunk, ModBlocks.SERPENTINE_SAPROLITE.get());
        int garnierite = count(chunk, ModBlocks.GARNIERITE_ORE.get());
        assertEquals(0.04, asbolane / (double) (asbolane + limonite), 0.015);
        assertEquals(0.08, garnierite / (double) (garnierite + saprolite), 0.02);
        assertEquals(0, count(chunk, ModBlocks.BAUXITE_ORE.get()) + count(chunk, ModBlocks.MOTTLED_CLAY.get()));
        assertTrue(count(chunk, ModBlocks.LATERITE_IRON_ORE.get()) > 0);
    }

    @Test
    void switchedOffOphioliteGivesBauxiteProfile() {
        ProtoChunk chunk = chunk(new ChunkPos(3, 3));
        new LateriteCarver(PARAMS, minerals(), new Plateau(PARAMS.plateau()), null).carve(chunk, SEED, PLATEAU);
        assertEquals(0, count(chunk, ModBlocks.NICKEL_LIMONITE_ORE.get()));
        assertTrue(count(chunk, ModBlocks.MOTTLED_CLAY.get()) > 0);
    }

    @Test
    void bowalShareOnSurface() {
        LateriteField field = new LateriteField(PARAMS);
        LateriteCarver carver = carver(minerals(), false);
        int closed = 0;
        int bare = 0;
        Random random = new Random(7);
        for (int c = 0; c < 80; c++) {
            ProtoChunk chunk = chunk(new ChunkPos(random.nextInt(20000) - 10000, random.nextInt(20000) - 10000));
            carver.carve(chunk, SEED, PLATEAU);
            ChunkPos pos = chunk.getPos();
            for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
                for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                    if (field.profile(SEED, x, z, new Column(GROUND, false, 1.0, false)).orElseThrow().closed()) {
                        closed++;
                        bare += at(chunk, x, GROUND, z) == ModBlocks.LATERITE_IRON_ORE.get() ? 1 : 0;
                    }
                    assertTrue(at(chunk, x, GROUND, z) != Blocks.GRASS_BLOCK);
                }
            }
        }
        assertEquals(0.15, bare / (double) closed, 0.04);
    }

    @Test
    void switchedOffOreLeavesHost() {
        List<ActiveMineral> minerals = minerals();
        minerals.removeIf(m -> m.ore().equals("bauxite"));
        Random random = new Random(1);
        for (int i = 0; i < 40; i++) {
            ProtoChunk chunk = chunk(new ChunkPos(random.nextInt(2000), random.nextInt(2000)));
            carver(minerals, false).carve(chunk, SEED, PLATEAU);
            assertEquals(0, count(chunk, ModBlocks.BAUXITE_ORE.get()));
        }
    }

    @Test
    void switchedOffLimoniteZoneHoldsNoOre() {
        List<ActiveMineral> minerals = minerals();
        minerals.removeIf(m -> m.ore().equals("asbolane") || m.ore().equals("nickel_limonite"));
        ProtoChunk chunk = chunk(new ChunkPos(3, 3));
        carver(minerals, true).carve(chunk, SEED, PLATEAU);
        assertEquals(0, count(chunk, ModBlocks.NICKEL_LIMONITE_ORE.get()));
        assertEquals(0, count(chunk, ModBlocks.ASBOLANE_ORE.get()));
        assertTrue(count(chunk, ModBlocks.MOTTLED_CLAY.get()) > 0);
    }

    @Test
    void lateriteSoilCoversSerpentiniteOutcrop() {
        ProtoChunk chunk = chunk(new ChunkPos(2, 2));
        BlockState outcrop = ModBlocks.SERPENTINITE.get().defaultBlockState();
        for (int x = 32; x < 48; x++) {
            for (int z = 32; z < 48; z++) {
                chunk.setBlockState(new BlockPos(x, GROUND, z), outcrop, false);
            }
        }
        carver(minerals(), true).carve(chunk, SEED, PLATEAU);
        assertEquals(0, count(chunk, ModBlocks.SERPENTINITE.get()));
    }

    @Test
    void profileStopsAtWaterAndForeignOre() {
        ProtoChunk chunk = chunk(new ChunkPos(0, 0));
        for (int y = GROUND - 1; y >= GROUND - 30; y--) {
            chunk.setBlockState(new BlockPos(4, y, 4), Blocks.IRON_ORE.defaultBlockState(), false);
        }
        chunk.setBlockState(new BlockPos(8, GROUND + 1, 8), Blocks.WATER.defaultBlockState(), false);
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        carver(minerals(), false).carve(chunk, SEED, PLATEAU);
        for (int y = GROUND - 30; y < GROUND; y++) {
            assertEquals(Blocks.IRON_ORE, at(chunk, 4, y, 4));
        }
        assertEquals(Blocks.GRASS_BLOCK, at(chunk, 8, GROUND, 8));
        assertEquals(Blocks.DIRT, at(chunk, 8, GROUND - 1, 8));
    }

    @Test
    void shapeIsOrderIndependent() {
        LateriteCarver first = carver(minerals(), false);
        LateriteCarver second = carver(minerals(), false);
        ProtoChunk a1 = chunk(new ChunkPos(5, 5));
        ProtoChunk b1 = chunk(new ChunkPos(6, 5));
        first.carve(a1, SEED, PLATEAU);
        first.carve(b1, SEED, PLATEAU);
        ProtoChunk b2 = chunk(new ChunkPos(6, 5));
        ProtoChunk a2 = chunk(new ChunkPos(5, 5));
        second.carve(b2, SEED, PLATEAU);
        second.carve(a2, SEED, PLATEAU);
        for (int x = 80; x < 112; x++) {
            for (int y = GROUND - 25; y <= GROUND; y++) {
                ProtoChunk one = x < 96 ? a1 : b1;
                ProtoChunk two = x < 96 ? a2 : b2;
                BlockState expected = one.getBlockState(new BlockPos(x, y, 85));
                assertEquals(expected, two.getBlockState(new BlockPos(x, y, 85)));
            }
        }
    }

    @Test
    void piecesDenserOverGaps() {
        int closed = 0;
        int gaps = 0;
        for (int x = 0; x < 300; x++) {
            for (int z = 0; z < 100; z++) {
                closed += LateriteSurfaceFeature.pieces(SEED, x, z, 1, true, PARAMS.surface()) > 0 ? 1 : 0;
                gaps += LateriteSurfaceFeature.pieces(SEED, x, z, 1, false, PARAMS.surface()) > 0 ? 1 : 0;
            }
        }
        assertEquals(5.0, gaps / (double) closed, 1.0);
        assertEquals(0, LateriteSurfaceFeature.pieces(SEED, 0, 0, 3, false, PARAMS.surface()));
    }
}
