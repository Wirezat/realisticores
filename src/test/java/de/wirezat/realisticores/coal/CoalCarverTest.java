package de.wirezat.realisticores.coal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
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
            chunk.setBlockState(block, block.getY() != SEAM_Y ? Blocks.STONE.defaultBlockState()
                    : block.getX() == 0 ? ModBlocks.MORKITE_BUDDING_COAL.get().defaultBlockState()
                    : Blocks.COAL_ORE.defaultBlockState(), false);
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

    @Test
    void fireBurnsMorkiteBudsLikeTheSeam() {
        ProtoChunk chunk = burnt(mod -> true);
        for (int z = 0; z < 16; z++) {
            assertFalse(chunk.getBlockState(new BlockPos(0, SEAM_Y, z)).is(ModBlocks.MORKITE_BUDDING_COAL.get()));
        }
    }

    private static int buds(Rank rank, Rock rock, Predicate<String> modLoaded) {
        return buds(rank, rock, TestOres.minerals(CoalBasin.ID, modLoaded));
    }

    private static int buds(Rank rank, Rock rock, List<ActiveMineral> minerals) {
        CoalOres.Seams seams = CoalOres.Seams.of(minerals);
        Map<String, CoalCarver.Accent> accents = CoalCarver.accents(seams.accessories());
        Optional<CoalCarver.Accent> bud = CoalCarver.bud(rank, seams, accents);
        BlockState seam = Blocks.COAL_ORE.defaultBlockState();
        int buds = 0;
        for (BlockPos block : BlockPos.betweenClosed(0, 0, 0, 15, 15, 15)) {
            BlockState state = CoalCarver.layerBlock(SEED, rock, Optional.of(seam), bud, Accessories.Sand.REDUCED,
                    accents, block.getX(), block.getY(), block.getZ());
            if (state.is(ModBlocks.MORKITE_BUDDING_COAL.get())
                    || state.is(ModBlocks.MORKITE_BUDDING_ANTHRACITE.get())) {
                assertTrue(state.is(rank == Rank.ANTHRACITE ? ModBlocks.MORKITE_BUDDING_ANTHRACITE.get()
                        : ModBlocks.MORKITE_BUDDING_COAL.get()), block.toString());
                buds++;
            } else {
                assertTrue(rock != Rock.SEAM || state == seam, block.toString());
            }
        }
        return buds;
    }

    @Test
    void morkiteBudsOnlyInHardCoalAndAnthracite() {
        assertTrue(buds(Rank.HARD_COAL, Rock.SEAM, mod -> true) > 0);
        assertTrue(buds(Rank.ANTHRACITE, Rock.SEAM, mod -> true) > 0);
        assertEquals(0, buds(Rank.HARD_COAL, Rock.FIRECLAY, mod -> true));
    }

    @Test
    void noMorkiteInLignite() {
        assertEquals(0, buds(Rank.LIGNITE, Rock.SEAM, mod -> true));
    }

    @Test
    void missingModLeavesTheSeam() {
        assertEquals(0, buds(Rank.HARD_COAL, Rock.SEAM, mod -> false));
        assertEquals(0, buds(Rank.ANTHRACITE, Rock.SEAM, mod -> false));
    }

    @Test
    void switchedOffCoalHoldsNoMorkite() {
        List<ActiveMineral> minerals = TestOres.minerals(CoalBasin.ID, mod -> true, Set.of("coal"));
        assertEquals(0, buds(Rank.HARD_COAL, Rock.SEAM, minerals));
        assertTrue(buds(Rank.ANTHRACITE, Rock.SEAM, minerals) > 0);
    }
}
