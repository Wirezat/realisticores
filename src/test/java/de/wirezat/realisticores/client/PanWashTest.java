package de.wirezat.realisticores.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.client.PanWash.Grain;
import de.wirezat.realisticores.placer.Placers;
import java.util.List;
import java.util.Map;
import java.util.OptionalInt;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import org.junit.jupiter.api.Test;

class PanWashTest {
    private static void assertGrain(Grain grain, Block... blocks) {
        for (Block block : blocks) {
            assertEquals(grain, PanWash.grain(block.defaultBlockState()), block.toString());
        }
    }

    @Test
    void grainFollowsTheWashedBlock() {
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                Tags.Blocks.SANDS, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.SAND),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.RED_SAND)),
                Tags.Blocks.GRAVELS, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.GRAVEL))));
        assertGrain(Grain.FINE, Blocks.SAND, Blocks.RED_SAND, ModBlocks.GOLD_PLACER_SAND.get());
        assertGrain(Grain.COARSE, Blocks.GRAVEL, ModBlocks.GOLD_PLACER_GRAVEL.get());
        assertGrain(Grain.CLUMP, Blocks.DIRT, Blocks.MUD);
    }

    @Test
    void everyPlacerShowsItsMineral() {
        Placers.all().forEach(placer -> assertTrue(
                PanWash.mineral(placer.get().defaultBlockState()).isPresent(), placer.getId().toString()));
        assertEquals(OptionalInt.of(0xFFFFFD4B),
                PanWash.mineral(ModBlocks.GOLD_PLACER_SAND.get().defaultBlockState()));
        assertEquals(OptionalInt.empty(), PanWash.mineral(Blocks.SAND.defaultBlockState()));
    }

    @Test
    void darkBlocksStayVisible() {
        assertEquals(0xFF6A6A6A, PanWash.tint(20, 20, 20));
        assertEquals(0xFFFFFFFF, PanWash.tint(230, 230, 230));
    }

    @Test
    void sedimentThinsOutUntilTheMineralIsLeft() {
        PanWash start = new PanWash(Grain.FINE, 0xFFFFFFFF, OptionalInt.of(0xFFFFFD4B), 0, 60);
        assertEquals(List.of(PanLayer.of("pan/water/4_2_17"), PanLayer.of("pan/swirl_calm/4_0"),
                PanLayer.of("pan/sediment/fine_0_0"),
                new PanLayer(PanLayer.of("pan/specks/0_0").sprite(), 0xFFFFFD4B)), start.frame(800).layers());
        PanWash end = new PanWash(Grain.FINE, 0xFFFFFFFF, OptionalInt.empty(), 59, 60);
        assertEquals(PanLayer.of("pan/sediment/fine_4_5"), end.frame(800).layers().getLast());
    }
}
