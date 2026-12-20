package de.wirezat.realisticores.coal;

import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class CoalCarverTest {
    private static final long SEED = 5L;
    private static final int SURFACE = 64;
    private static final int SEAM_Y = 62;
    private static final int FIRE_DEPTH = 4;

    @BeforeAll
    static void bindTags() {
        BuiltInRegistries.BLOCK.bindTags(Map.of(BlockTags.BASE_STONE_OVERWORLD,
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE))));
    }

    private static ProtoChunk burnt(Predicate<String> modLoaded) {
        ProtoChunk chunk = new ProtoChunk(ChunkPos.ZERO, UpgradeData.EMPTY, LevelHeightAccessor.create(-64, 384),
                TestBiomes.REGISTRY, null);
        chunk.setPersistedStatus(ChunkStatus.SURFACE);
        Map<String, CoalCarver.Accent> accents = CoalCarver.accents(TestOres.minerals(CoalBasin.ID, modLoaded));
        BlockState burning = ModBlocks.BURNING_COAL_SEAM.get().defaultBlockState();
        for (BlockPos block : BlockPos.betweenClosed(0, 40, 0, 15, SURFACE, 15)) {
            chunk.setBlockState(block, block.getY() == SEAM_Y ? Blocks.COAL_ORE.defaultBlockState()
                    : Blocks.STONE.defaultBlockState(), false);
        }
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                CoalCarver.burn(chunk, SEED, x, z, SURFACE, FIRE_DEPTH, burning,
                        Optional.of(Blocks.COAL_ORE.defaultBlockState()), accents);
            }
        }
        return chunk;
    }

    @Test
    void banglumOnlyInTheFireZone() {
        ProtoChunk chunk = burnt(mod -> true);
        int banglum = 0;
        int inSeam = 0;
        for (BlockPos block : BlockPos.betweenClosed(0, 40, 0, 15, SURFACE + 2, 15)) {
            if (chunk.getBlockState(block).is(ModBlocks.CLINKER_BANGLUM_ORE.get())) {
                assertTrue(block.getY() > SURFACE - FIRE_DEPTH && block.getY() <= SURFACE, block.toString());
                banglum++;
                inSeam += block.getY() == SEAM_Y ? 1 : 0;
            }
        }
        assertTrue(banglum > inSeam);
        assertTrue(inSeam > 0);
    }

    @Test
    void missingModLeavesClinker() {
        ProtoChunk rich = burnt(mod -> true);
        ProtoChunk poor = burnt(mod -> false);
        int banglum = 0;
        for (BlockPos block : BlockPos.betweenClosed(0, 40, 0, 15, SURFACE, 15)) {
            if (rich.getBlockState(block).is(ModBlocks.CLINKER_BANGLUM_ORE.get())) {
                BlockState state = poor.getBlockState(block);
                assertTrue(state.is(ModBlocks.CLINKER.get()) || state.is(ModBlocks.BURNING_COAL_SEAM.get()),
                        block.toString());
                banglum++;
            }
        }
        assertTrue(banglum > 0);
    }
}
