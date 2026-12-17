package de.wirezat.realisticores.worldgen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class GroundTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void lowPlantsStandOnTheGroundButAreNotPartOfIt() {
        assertTrue(Ground.isPlant(Blocks.SHORT_GRASS.defaultBlockState()));
        assertTrue(Ground.isPlant(Blocks.POPPY.defaultBlockState()));
        assertFalse(Ground.isPlant(Blocks.SAND.defaultBlockState()));
        assertFalse(Ground.isPlant(Blocks.AIR.defaultBlockState()));
        assertFalse(Ground.isPlant(Blocks.WATER.defaultBlockState()));
    }
}
