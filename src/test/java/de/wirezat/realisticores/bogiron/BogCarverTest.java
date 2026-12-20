package de.wirezat.realisticores.bogiron;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Lifecycle;
import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.worldgen.IntRange;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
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
import org.junit.jupiter.api.Test;

class BogCarverTest {
    private static final long SEED = 7L;
    private static final int SEA = 63;
    private static final String MOD = "realisticores:";

    private static ActiveMineral mineral(String ore, String zone, double fraction, String block) {
        return new ActiveMineral(ore, List.of(zone), fraction, false, block, !block.isEmpty(), Map.of());
    }

    private static List<ActiveMineral> minerals(String bogIronBlock) {
        return List.of(mineral("bog_iron", "CRUST", 1.0, bogIronBlock),
                mineral("wad", "LAKE_BED", 0.08, MOD + "wad_ore"),
                mineral("lake_iron", "LAKE_BED", 1.0, MOD + "lake_iron_ore"),
                new ActiveMineral("siderite", List.of("SUBSOIL"), 0.04, false, MOD + "shale_ironstone_ore", true,
                        Map.of("SUBSOIL", MOD + "clay_ironstone_ore")),
                mineral("vivianite", "SUBSOIL", 0.01, MOD + "vivianite_ore"),
                new ActiveMineral("pyrite", List.of("LAKE_MUD"), 0.03, false, MOD + "black_shale_pyrite_ore", true,
                        Map.of("LAKE_MUD", MOD + "mud_pyrite_ore")));
    }

    private static BogCarver carver(IntRange depth, List<ActiveMineral> minerals) {
        BogIronParams d = BogIronParams.defaults();
        BogIronParams params = new BogIronParams(d.lowland(),
                new BogIronParams.CrustParams(1.0, d.crust().wavelength(), depth, depth.max() == 0 ? 1.0 : 0.0,
                        d.crust().depthWavelength(), new IntRange(1, 1), 2),
                new BogIronParams.LakeParams(1.0, 4, 2),
                new BogIronParams.RichnessParams(1.0, 1.0, 512.0), d.surface());
        return new BogCarver(params, minerals);
    }

    private static ProtoChunk chunk(Block soil, Block top, int waterDepth, Block bed) {
        MappedRegistry<Biome> biomes = new MappedRegistry<>(Registries.BIOME, Lifecycle.stable());
        Registry.register(biomes, Biomes.PLAINS,
                VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS).value());
        biomes.freeze();
        ProtoChunk chunk = new ProtoChunk(ChunkPos.ZERO, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384),
                biomes, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int ground = waterDepth > 0 ? SEA - waterDepth : 64;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                for (int y = -64; y <= ground; y++) {
                    Block block = y > ground - 4 ? (y == ground ? top : soil) : Blocks.STONE;
                    chunk.setBlockState(pos.set(x, y, z), (waterDepth > 0 && y > ground - 4 ? bed : block)
                            .defaultBlockState(), false);
                }
                for (int y = ground + 1; y <= ground + waterDepth; y++) {
                    chunk.setBlockState(pos.set(x, y, z), Blocks.WATER.defaultBlockState(), false);
                }
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG,
                Heightmap.Types.WORLD_SURFACE_WG));
        return chunk;
    }

    private static List<BlockState> column(ProtoChunk chunk, int x, int z, int from, int to) {
        List<BlockState> states = new ArrayList<>();
        for (int y = to; y >= from; y--) {
            states.add(chunk.getBlockState(new BlockPos(x, y, z)));
        }
        return states;
    }

    @Test
    void writesCrustIntoDirtOnly() {
        ProtoChunk chunk = chunk(Blocks.DIRT, Blocks.GRASS_BLOCK, 0, null);
        carver(new IntRange(1, 1), minerals(MOD + "bog_iron_ore")).carve(chunk, SEED, SEA);
        assertTrue(chunk.getBlockState(new BlockPos(5, 63, 5)).is(ModBlocks.BOG_IRON_ORE.get()));
        assertTrue(chunk.getBlockState(new BlockPos(5, 60, 5)).is(Blocks.STONE));
    }

    @Test
    void crustAtSurfaceKeepsGrassCover() {
        ProtoChunk chunk = chunk(Blocks.DIRT, Blocks.GRASS_BLOCK, 0, null);
        carver(new IntRange(0, 0), minerals(MOD + "bog_iron_ore")).carve(chunk, SEED, SEA);
        assertTrue(chunk.getBlockState(new BlockPos(5, 64, 5)).is(ModBlocks.GRASSY_BOG_IRON_ORE.get()));
    }

    @Test
    void writesClayLayerUnderCrust() {
        ProtoChunk chunk = chunk(Blocks.DIRT, Blocks.GRASS_BLOCK, 0, null);
        carver(new IntRange(0, 0), minerals(MOD + "bog_iron_ore")).carve(chunk, SEED, SEA);
        for (int x = 0; x < 16; x++) {
            for (BlockState state : column(chunk, x, 3, 62, 63)) {
                assertTrue(state.is(Blocks.CLAY) || state.is(ModBlocks.CLAY_IRONSTONE_ORE.get())
                        || state.is(ModBlocks.VIVIANITE_ORE.get()), state.toString());
            }
        }
    }

    @Test
    void skipsModSoil() {
        ProtoChunk chunk = chunk(ModBlocks.COALY_DIRT.get(), Blocks.GRASS_BLOCK, 0, null);
        carver(new IntRange(1, 1), minerals(MOD + "bog_iron_ore")).carve(chunk, SEED, SEA);
        assertEquals(List.of(ModBlocks.COALY_DIRT.get().defaultBlockState(),
                ModBlocks.COALY_DIRT.get().defaultBlockState()), column(chunk, 5, 5, 62, 63));
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                assertTrue(chunk.getBlockState(new BlockPos(x, 64, z)).is(Blocks.GRASS_BLOCK), "ochre over coal soil");
            }
        }
    }

    @Test
    void disabledOreKeepsHostBlock() {
        ProtoChunk chunk = chunk(Blocks.DIRT, Blocks.GRASS_BLOCK, 0, null);
        carver(new IntRange(1, 1), minerals("")).carve(chunk, SEED, SEA);
        boolean ochre = false;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                assertTrue(chunk.getBlockState(new BlockPos(x, 63, z)).is(Blocks.DIRT));
                ochre |= chunk.getBlockState(new BlockPos(x, 64, z)).is(ModBlocks.OCHRE_GRASS_BLOCK.get());
            }
        }
        assertTrue(ochre, "no ochre grass over the crust");
    }

    @Test
    void lakeOrePatchSitsInMud() {
        ProtoChunk chunk = chunk(Blocks.SAND, Blocks.SAND, 3, Blocks.SAND);
        carver(new IntRange(1, 1), minerals(MOD + "bog_iron_ore")).carve(chunk, SEED, SEA);
        BlockState top = chunk.getBlockState(new BlockPos(5, 60, 5));
        assertTrue(top.is(ModBlocks.LAKE_IRON_ORE.get()) || top.is(ModBlocks.WAD_ORE.get()), top.toString());
        for (BlockState state : column(chunk, 5, 5, 58, 59)) {
            assertTrue(state.is(Blocks.MUD) || state.is(ModBlocks.MUD_PYRITE_ORE.get()), state.toString());
        }
    }

    @Test
    void disabledLakeOreKeepsBed() {
        List<ActiveMineral> minerals = new ArrayList<>(minerals(MOD + "bog_iron_ore"));
        minerals.set(2, mineral("lake_iron", "LAKE_BED", 1.0, ""));
        ProtoChunk chunk = chunk(Blocks.SAND, Blocks.SAND, 3, Blocks.SAND);
        carver(new IntRange(1, 1), minerals).carve(chunk, SEED, SEA);
        int sand = 0;
        for (int x = 0; x < 16; x++) {
            sand += chunk.getBlockState(new BlockPos(x, 60, 5)).is(Blocks.SAND) ? 1 : 0;
        }
        assertTrue(sand > 8, "bed turned to mud: " + sand);
    }

    @Test
    void aquariumOnlyOnTheLakeBed() {
        ProtoChunk lake = chunk(Blocks.SAND, Blocks.SAND, 3, Blocks.SAND);
        ProtoChunk dry = chunk(Blocks.DIRT, Blocks.GRASS_BLOCK, 0, null);
        carver(new IntRange(1, 1), TestOres.minerals(BogIronDeposit.ID, mod -> true)).carve(lake, SEED, SEA);
        carver(new IntRange(1, 1), TestOres.minerals(BogIronDeposit.ID, mod -> true)).carve(dry, SEED, SEA);
        int aquarium = 0;
        for (BlockPos block : BlockPos.betweenClosed(0, -64, 0, 15, 80, 15)) {
            assertFalse(dry.getBlockState(block).is(ModBlocks.LAKE_AQUARIUM_ORE.get()), block.toString());
            if (lake.getBlockState(block).is(ModBlocks.LAKE_AQUARIUM_ORE.get())) {
                assertEquals(SEA - 3, block.getY(), block.toString());
                aquarium++;
            }
        }
        assertTrue(aquarium > 0);
    }

    @Test
    void missingModLeavesLakeIron() {
        ProtoChunk rich = chunk(Blocks.SAND, Blocks.SAND, 3, Blocks.SAND);
        ProtoChunk poor = chunk(Blocks.SAND, Blocks.SAND, 3, Blocks.SAND);
        carver(new IntRange(1, 1), TestOres.minerals(BogIronDeposit.ID, mod -> true)).carve(rich, SEED, SEA);
        carver(new IntRange(1, 1), TestOres.minerals(BogIronDeposit.ID, mod -> false)).carve(poor, SEED, SEA);
        int aquarium = 0;
        for (BlockPos block : BlockPos.betweenClosed(0, SEA - 3, 0, 15, SEA - 3, 15)) {
            if (rich.getBlockState(block).is(ModBlocks.LAKE_AQUARIUM_ORE.get())) {
                BlockState state = poor.getBlockState(block);
                assertTrue(state.is(ModBlocks.LAKE_IRON_ORE.get()) || state.is(ModBlocks.WAD_ORE.get()),
                        block.toString());
                aquarium++;
            }
        }
        assertTrue(aquarium > 0);
    }

    @Test
    void overriddenCrustHasNoGrassCover() {
        ProtoChunk chunk = chunk(Blocks.DIRT, Blocks.GRASS_BLOCK, 0, null);
        carver(new IntRange(0, 0), minerals("minecraft:iron_ore")).carve(chunk, SEED, SEA);
        assertTrue(chunk.getBlockState(new BlockPos(5, 64, 5)).is(Blocks.IRON_ORE));
    }

    @Test
    void sandyLowlandCarriesCrust() {
        ProtoChunk chunk = chunk(Blocks.SAND, Blocks.SAND, 0, null);
        carver(new IntRange(1, 1), minerals(MOD + "bog_iron_ore")).carve(chunk, SEED, SEA);
        assertTrue(chunk.getBlockState(new BlockPos(5, 63, 5)).is(ModBlocks.BOG_IRON_ORE.get()));
    }

    @Test
    void hintsNeedCrustOrHost() {
        BogCarver carver = carver(new IntRange(1, 1), minerals(MOD + "bog_iron_ore"));
        assertTrue(carver.holdsCrust(ModBlocks.BOG_IRON_ORE.get().defaultBlockState()));
        assertTrue(carver.holdsCrust(Blocks.DIRT.defaultBlockState()));
        assertFalse(carver.holdsCrust(ModBlocks.COALY_DIRT.get().defaultBlockState()));
        assertFalse(carver.holdsCrust(Blocks.STONE.defaultBlockState()));
    }

    @Test
    void piecesFollowTheirOre() {
        BogCarver carver = carver(new IntRange(1, 1), minerals(""));
        assertFalse(carver.oreOn("bog_iron"));
        assertTrue(carver.oreOn("lake_iron"));
    }
}
