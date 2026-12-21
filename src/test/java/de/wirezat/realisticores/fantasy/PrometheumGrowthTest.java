package de.wirezat.realisticores.fantasy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PrometheumGrowthTest {
    private static final BlockState AIR = Blocks.AIR.defaultBlockState();

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.BLOCK.bindTags(
                Map.of(BlockTags.LEAVES, List.of(Blocks.OAK_LEAVES.builtInRegistryHolder())));
    }

    private static BlockState tuber(int age) {
        return ModBlocks.PROMETHEUM_TUBER.get().defaultBlockState().setValue(PrometheumTuberBlock.AGE, age);
    }

    @Test
    void tuberGrowsOnlyIntoAirBelow() {
        assertEquals(Optional.of(tuber(0)), PrometheumGrowth.next(AIR));
        assertEquals(Optional.of(tuber(1)), PrometheumGrowth.next(tuber(0)));
        assertEquals(Optional.of(tuber(2)), PrometheumGrowth.next(tuber(1)));
        assertEquals(Optional.empty(), PrometheumGrowth.next(Blocks.STONE.defaultBlockState()));
    }

    @Test
    void tuberStopsWhenRipe() {
        assertEquals(Optional.empty(), PrometheumGrowth.next(tuber(2)));
    }

    @Test
    void plantsAboveAllowGrowth() {
        assertTrue(PrometheumGrowth.planted(k -> k == 32 ? Blocks.OAK_LEAVES.defaultBlockState() : AIR, 32));
    }

    @Test
    void bareGroundStopsGrowth() {
        assertFalse(PrometheumGrowth.planted(k -> k == 20 ? Blocks.STONE.defaultBlockState() : AIR, 32));
        assertFalse(PrometheumGrowth.planted(k -> k == 33 ? Blocks.OAK_LEAVES.defaultBlockState() : AIR, 32));
    }
}
