package de.wirezat.realisticores.worldgen;

import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.UpgradeData;
import org.junit.jupiter.api.Test;

class GossanSoilTest {
    @Test
    void clearsPlantsButKeepsWaterAboveGossan() {
        BuiltInRegistries.BLOCK.bindTags(Map.of(BlockTags.DIRT,
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.DIRT))));
        ProtoChunk chunk = new ProtoChunk(new ChunkPos(0, 0), UpgradeData.EMPTY,
                LevelHeightAccessor.create(-64, 384), TestBiomes.REGISTRY, null);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int gossan = 0;
        for (int x = 0; x < 16; x++) {
            for (int z = 0; z < 16; z++) {
                chunk.setBlockState(pos.set(x, 60, z), Blocks.DIRT.defaultBlockState(), false);
                boolean wet = z < 8;
                chunk.setBlockState(pos.set(x, 61, z), (wet ? Blocks.WATER : Blocks.SHORT_GRASS).defaultBlockState(),
                        false);
                GossanSoil.stain(chunk, pos, 5L, x, z, 59, 60);
                if (chunk.getBlockState(pos.set(x, 60, z)).is(ModBlocks.GOSSAN.get())) {
                    gossan++;
                    assertTrue(chunk.getBlockState(pos.set(x, 61, z)).is(wet ? Blocks.WATER : Blocks.AIR),
                            pos.toString());
                }
            }
        }
        assertTrue(gossan > 16, "gossan columns: " + gossan);
    }
}
