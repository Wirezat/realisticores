package de.wirezat.realisticores.fantasy;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.wirezat.realisticores.ModBlocks;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class MorkiteGrowthTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void budGrowsThroughTheStagesIntoACluster() {
        assertEquals(Optional.of(ModBlocks.SMALL_MORKITE_BUD.get()),
                MorkiteGrowth.next(Blocks.AIR.defaultBlockState()));
        assertEquals(Optional.of(ModBlocks.SMALL_MORKITE_BUD.get()),
                MorkiteGrowth.next(Blocks.WATER.defaultBlockState()));
        assertEquals(Optional.of(ModBlocks.MEDIUM_MORKITE_BUD.get()),
                MorkiteGrowth.next(ModBlocks.SMALL_MORKITE_BUD.get().defaultBlockState()));
        assertEquals(Optional.of(ModBlocks.LARGE_MORKITE_BUD.get()),
                MorkiteGrowth.next(ModBlocks.MEDIUM_MORKITE_BUD.get().defaultBlockState()));
        assertEquals(Optional.of(ModBlocks.MORKITE_CLUSTER.get()),
                MorkiteGrowth.next(ModBlocks.LARGE_MORKITE_BUD.get().defaultBlockState()));
        assertEquals(Optional.empty(), MorkiteGrowth.next(ModBlocks.MORKITE_CLUSTER.get().defaultBlockState()));
    }

    @Test
    void budNeedsAirOrWater() {
        assertEquals(Optional.empty(), MorkiteGrowth.next(Blocks.STONE.defaultBlockState()));
        assertEquals(Optional.empty(),
                MorkiteGrowth.next(Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 1)));
    }
}
