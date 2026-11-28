package de.wirezat.realisticores.bogiron;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.OptionalInt;
import java.util.function.IntFunction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.Test;

class SheenGrowthTest {
    private static final BlockState WATER = Blocks.WATER.defaultBlockState();
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    private static IntFunction<BlockState> column(int water, BlockState liquid) {
        return k -> k <= water ? liquid : AIR;
    }

    @Test
    void airAboveStillWaterIsTarget() {
        assertEquals(OptionalInt.of(3), SheenGrowth.target(column(2, WATER), 4));
    }

    @Test
    void flowingWaterIsNoTarget() {
        assertEquals(OptionalInt.empty(), SheenGrowth.target(column(2, WATER.setValue(LiquidBlock.LEVEL, 1)), 4));
    }

    @Test
    void tooDeepIsNoTarget() {
        assertEquals(OptionalInt.empty(), SheenGrowth.target(column(5, WATER), 4));
    }

    @Test
    void dryOreIsNoTarget() {
        assertEquals(OptionalInt.empty(), SheenGrowth.target(column(0, WATER), 4));
    }

    @Test
    void lavaIsNoTarget() {
        assertEquals(OptionalInt.empty(), SheenGrowth.target(column(2, Blocks.LAVA.defaultBlockState()), 4));
    }
}
