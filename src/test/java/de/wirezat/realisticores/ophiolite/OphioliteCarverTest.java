package de.wirezat.realisticores.ophiolite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.ore.Deposits;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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

class OphioliteCarverTest {
    private static final long SEED = 11L;
    private static final int GROUND = 90;
    private static final OphioliteParams PARAMS = OphioliteParams.defaults();
    private static final TerrainProbe PROBE = TestBiomes.probe(63, (x, z) -> GROUND, (x, z) -> Biomes.PLAINS);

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

    private static ProtoChunk chunk(ChunkPos pos, int soil) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384),
                TestBiomes.REGISTRY, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = -64; y <= GROUND; y++) {
                    Block b = y == GROUND ? Blocks.GRASS_BLOCK : y > GROUND - soil ? Blocks.DIRT : Blocks.STONE;
                    chunk.setBlockState(block.set(x, y, z), b.defaultBlockState(), false);
                }
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        return chunk;
    }

    private static Massif massif(MassifGenerator generator) {
        return generator.nearest(SEED, PROBE, 0, 0, 20000).orElseThrow();
    }

    @Test
    void readsOphiolite() {
        assertEquals(List.of("orichalcum", "podiform_chromite"), OreConfig.registry().deposits().get(Ophiolite.ID)
                .minerals().stream().map(mineral -> mineral.ore()).toList());
        assertSame(Ophiolite.INSTANCE, Deposits.ALL.get(0));
    }

    @Test
    void carvesOnlyBaseStone() {
        MassifGenerator generator = new MassifGenerator(PARAMS);
        Massif m = massif(generator);
        ProtoChunk chunk = chunk(new ChunkPos(new BlockPos(m.x(), 0, m.z())), 3);
        BlockPos ore = new BlockPos(m.x(), GROUND - 10, m.z());
        BlockPos air = ore.below(2);
        chunk.setBlockState(ore, Blocks.IRON_ORE.defaultBlockState(), false);
        chunk.setBlockState(air, Blocks.AIR.defaultBlockState(), false);
        new OphioliteCarver(PARAMS, generator, Optional.empty(), Optional.empty()).carve(chunk, SEED, PROBE);
        assertTrue(chunk.getBlockState(ore).is(Blocks.IRON_ORE));
        assertTrue(chunk.getBlockState(air).isAir());
        assertTrue(chunk.getBlockState(new BlockPos(m.x(), GROUND - 1, m.z())).is(Blocks.DIRT));
        BlockState rock = chunk.getBlockState(new BlockPos(m.x(), GROUND - 5, m.z()));
        assertTrue(rock.is(ModBlocks.SERPENTINITE.get()) || rock.is(ModBlocks.PERIDOTITE.get()), rock.toString());
    }

    @Test
    void barrenSoilOnlyOverMassif() {
        MassifGenerator generator = new MassifGenerator(PARAMS);
        OphioliteCarver carver = new OphioliteCarver(PARAMS, generator, Optional.empty(), Optional.empty());
        Massif m = massif(generator);
        int inside = 0;
        int barren = 0;
        int outsideBarren = 0;
        ChunkPos centre = new ChunkPos(new BlockPos(m.x(), 0, m.z()));
        for (int cx = -6; cx <= 6; cx++) {
            for (int cz = -6; cz <= 6; cz++) {
                ChunkPos pos = new ChunkPos(centre.x + cx, centre.z + cz);
                ProtoChunk chunk = chunk(pos, 3);
                carver.carve(chunk, SEED, PROBE);
                for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
                    for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                        boolean coarse = chunk.getBlockState(new BlockPos(x, GROUND, z)).is(Blocks.COARSE_DIRT);
                        if (generator.shape().edge(m, SEED, x, z) <= 1.0) {
                            inside++;
                            barren += coarse ? 1 : 0;
                        } else {
                            outsideBarren += coarse ? 1 : 0;
                        }
                    }
                }
            }
        }
        assertTrue(inside > 2000, "footprint columns: " + inside);
        assertEquals(0.5, barren / (double) inside, 0.05);
        assertEquals(0, outsideBarren);
    }

    @Test
    void shapeIsChunkIndependent() {
        MassifGenerator generator = new MassifGenerator(PARAMS);
        Massif m = massif(generator);
        ChunkPos pos = new ChunkPos(new BlockPos(m.x() + 20, 0, m.z()));
        ProtoChunk chunk = chunk(pos, 3);
        new OphioliteCarver(PARAMS, generator, Optional.empty(), Optional.empty()).carve(chunk, SEED, PROBE);
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = GROUND - 60; y <= GROUND - 3; y++) {
                    Optional<Block> expected = generator.shape().edge(m, SEED, x, z) <= 1.0
                            ? generator.shape().rock(m, SEED, x, y, z, GROUND) : Optional.empty();
                    assertEquals(expected.orElse(Blocks.STONE), chunk.getBlockState(new BlockPos(x, y, z)).getBlock());
                }
            }
        }
    }

    @Test
    void outcropWhereSoilIsThin() {
        MassifGenerator generator = new MassifGenerator(PARAMS);
        Massif m = massif(generator);
        ChunkPos pos = new ChunkPos(new BlockPos(m.x(), 0, m.z()));
        ProtoChunk thin = chunk(pos, 1);
        ProtoChunk thick = chunk(pos, 3);
        new OphioliteCarver(PARAMS, generator, Optional.empty(), Optional.empty()).carve(thin, SEED, PROBE);
        new OphioliteCarver(PARAMS, generator, Optional.empty(), Optional.empty()).carve(thick, SEED, PROBE);
        BlockPos top = new BlockPos(m.x(), GROUND, m.z());
        assertTrue(thin.getBlockState(top).is(ModBlocks.SERPENTINITE.get()), thin.getBlockState(top).toString());
        assertTrue(thick.getBlockState(top).is(Blocks.GRASS_BLOCK) || thick.getBlockState(top).is(Blocks.COARSE_DIRT));
    }
}
