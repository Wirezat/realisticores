package de.wirezat.realisticores.kimberlite;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.mojang.serialization.Lifecycle;
import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.worldgen.Climate;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.MappedRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.Heightmap;
import org.junit.jupiter.api.Test;

class KimberliteSoilTest {
    private static final long SEED = 4242L;
    private static final int GROUND = 80;
    private static final TerrainProbe FLAT = new TerrainProbe() {
        @Override
        public int terrainHeight(int x, int z) {
            return GROUND;
        }

        @Override
        public Climate climate(int x, int z) {
            return Climate.DRY;
        }

        @Override
        public boolean hasPrecipitation(int x, int y, int z) {
            return false;
        }

        @Override
        public int seaLevel() {
            return 63;
        }
    };

    private static ProtoChunk carved(ChunkPos pos, Registry<Biome> biomes) {
        ProtoChunk chunk = new ProtoChunk(pos, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384), biomes, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = -64; y < GROUND - 3; y++) {
                    chunk.setBlockState(block.set(x, y, z), Blocks.STONE.defaultBlockState(), false);
                }
                for (int y = GROUND - 3; y < GROUND; y++) {
                    chunk.setBlockState(block.set(x, y, z), Blocks.DIRT.defaultBlockState(), false);
                }
                chunk.setBlockState(block.set(x, GROUND, z), Blocks.GRASS_BLOCK.defaultBlockState(), false);
            }
        }
        Heightmap.primeHeightmaps(chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
        KimberliteCarver.carve(chunk, SEED, FLAT, 63);
        return chunk;
    }

    private static boolean holds(ProtoChunk chunk, Block wanted) {
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        ChunkPos pos = chunk.getPos();
        for (int x = pos.getMinBlockX(); x <= pos.getMaxBlockX(); x++) {
            for (int z = pos.getMinBlockZ(); z <= pos.getMaxBlockZ(); z++) {
                for (int y = GROUND - 30; y <= GROUND; y++) {
                    if (chunk.getBlockState(block.set(x, y, z)).is(wanted)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Test
    void soilOverThePipeHoldsGarnets() {
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                BlockTags.BASE_STONE_OVERWORLD, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE)),
                BlockTags.DIRT, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.DIRT),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.GRASS_BLOCK))));
        MappedRegistry<Biome> biomes = new MappedRegistry<>(Registries.BIOME, Lifecycle.stable());
        Registry.register(biomes, Biomes.PLAINS,
                VanillaRegistries.createLookup().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.PLAINS).value());
        biomes.freeze();
        Pipe pipe = Kimberlite.generator().pipesNear(SEED, -60000, -60000, 60000, 60000).get(0);
        ChunkPos centre = new ChunkPos(new BlockPos(pipe.x(), 0, pipe.z()));
        boolean garnets = false;
        for (int dx = -1; dx <= 1 && !garnets; dx++) {
            for (int dz = -1; dz <= 1 && !garnets; dz++) {
                ProtoChunk chunk = carved(new ChunkPos(centre.x + dx, centre.z + dz), biomes);
                garnets = holds(chunk, ModBlocks.PYROPE_DIRT.get()) || holds(chunk, ModBlocks.PYROPE_GRASS_BLOCK.get());
            }
        }
        assertTrue(garnets);
    }
}
