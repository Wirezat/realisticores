package de.wirezat.realisticores.fantasy;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.laterite.Laterite;
import de.wirezat.realisticores.ore.ActiveMineral;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PrometheumRootsFeatureTest {
    private static final long SEED = 7L;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static int replaced(ActiveMineral prometheum, Block block) {
        int n = 0;
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 15, 15, 15)) {
            Optional<?> next = PrometheumRootsFeature.replace(prometheum, SEED, block.defaultBlockState(),
                    pos.getX(), pos.getY(), pos.getZ());
            if (next.isPresent()) {
                assertEquals(Optional.of(ModBlocks.PROMETHEUM_ROOT_SOIL.get().defaultBlockState()), next);
                n++;
            }
        }
        return n;
    }

    @Test
    void lushFeatureNeedsTheMod() {
        assertEquals(Optional.empty(),
                PrometheumRootsFeature.prometheum(TestOres.minerals(Laterite.ID, mod -> false)));
    }

    @Test
    void lushFeatureReplacesOnlyRootedDirt() {
        ActiveMineral prometheum = PrometheumRootsFeature.prometheum(TestOres.minerals(Laterite.ID, mod -> true))
                .orElseThrow();
        assertTrue(replaced(prometheum, Blocks.ROOTED_DIRT) > 0);
        assertEquals(0, replaced(prometheum, Blocks.DIRT));
        assertEquals(0, replaced(prometheum, Blocks.STONE));
    }
}
