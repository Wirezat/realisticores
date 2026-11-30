package de.wirezat.realisticores.placer;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.indicator.PanItem;
import de.wirezat.realisticores.ore.Placer;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PlacerYieldTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static Placer gold() {
        return PlacerYield.of(ModBlocks.GOLD_PLACER_GRAVEL.get().defaultBlockState()).orElseThrow().placer()
                .orElseThrow();
    }

    @Test
    void rollStaysInRange() {
        RandomSource random = RandomSource.create(1L);
        for (int i = 0; i < 1000; i++) {
            int count = PlacerYield.roll(gold(), random);
            assertTrue(count >= 2 && count <= 5, Integer.toString(count));
        }
    }

    @Test
    void silkTouchDoesNotKeepPlacer() {
        assertFalse(PanItem.keepsBlock(ModBlocks.GOLD_PLACER_GRAVEL.get().defaultBlockState(), true));
        assertTrue(PanItem.keepsBlock(Blocks.GRAVEL.defaultBlockState(), true));
    }
}
