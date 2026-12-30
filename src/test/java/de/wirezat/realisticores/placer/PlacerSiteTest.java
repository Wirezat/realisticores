package de.wirezat.realisticores.placer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PlacerSiteTest {
    private static final PlacerParams PARAMS = PlacerParams.defaults();
    private static final List<PlacerSite.Chance> GOLD = List.of(PlacerSite.Chance.of("gold", 1.0, 1.0, true, 12,
            PARAMS));

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                BlockTags.LOGS, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.OAK_LOG)),
                BlockTags.LEAVES, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.OAK_LEAVES)),
                BlockTags.ICE, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.ICE),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.PACKED_ICE))));
    }

    private static PlacerSite.Column column(int water, int up, int down) {
        return new PlacerSite.Column(Blocks.GRAVEL, water, 60, 60 + up, 60 - down);
    }

    private static Optional<String> pick(PlacerSite.Column column, List<PlacerSite.Chance> chances) {
        return PlacerSite.pick(column, chances, PARAMS, 42L, 5, 7);
    }

    @Test
    void gravelUnderWaterOnDenseTrailBecomesPlacer() {
        assertEquals(Optional.of("gold"), pick(column(2, 0, 0), GOLD));
    }

    @Test
    void noTrailNoPlacer() {
        assertTrue(pick(column(2, 0, 0), List.of()).isEmpty());
    }

    @Test
    void landGravelWithoutSlopeBreakStays() {
        assertTrue(pick(column(0, 0, 0), GOLD).isEmpty());
    }

    @Test
    void landGravelBelowSlopeBreakBecomesPlacer() {
        assertEquals(Optional.of("gold"), pick(column(0, 6, 0), GOLD));
    }

    @Test
    void treesIceAndWaterAreNoGround() {
        assertTrue(PlacerSite.isGround(Blocks.GRAVEL.defaultBlockState()));
        assertTrue(PlacerSite.isGround(Blocks.STONE.defaultBlockState()));
        assertFalse(PlacerSite.isGround(Blocks.OAK_LOG.defaultBlockState()));
        assertFalse(PlacerSite.isGround(Blocks.OAK_LEAVES.defaultBlockState()));
        assertFalse(PlacerSite.isGround(Blocks.ICE.defaultBlockState()));
        assertFalse(PlacerSite.isGround(Blocks.PACKED_ICE.defaultBlockState()));
        assertFalse(PlacerSite.isGround(Blocks.WATER.defaultBlockState()));
    }

    @Test
    void deeperThanMaxSeaDepthStays() {
        assertTrue(pick(column(20, 0, 0), GOLD).isEmpty());
    }

    @Test
    void stoneIsNoHost() {
        assertTrue(pick(new PlacerSite.Column(Blocks.STONE, 2, 60, 60, 60), GOLD).isEmpty());
    }

    @Test
    void disabledOreGivesNoChance() {
        assertEquals(0.0, PlacerSite.Chance.of("diamond", 1.0, 1.0, false, 12, PARAMS).value());
        assertEquals(0.3, PlacerSite.Chance.of("ilmenite", 1.0, 0.3, true, 12, PARAMS).value());
    }

    @Test
    void thinTrailGivesNoChance() {
        assertEquals(0.0, PlacerSite.Chance.of("gold", 0.04, 1.0, true, 12, PARAMS).value());
    }

    @Test
    void densestChanceWins() {
        List<PlacerSite.Chance> chances = List.of(PlacerSite.Chance.of("gold", 1.0, 0.2, true, 12, PARAMS),
                PlacerSite.Chance.of("magnetite", 1.0, 1.0, true, 12, PARAMS));
        assertEquals(Optional.of("magnetite"), pick(column(2, 0, 0), chances));
    }

    @Test
    void rareMineralFormsBesideTheStrongest() {
        PlacerSite.Chance gold = PlacerSite.Chance.of("gold", 1.0, 0.25, true, 12, PARAMS);
        PlacerSite.Chance truesilver = PlacerSite.Chance.of("truesilver", 1.0, 0.025, true, 12, PARAMS);
        int golds = 0;
        int truesilvers = 0;
        for (int x = 0; x < 200; x++) {
            for (int z = 0; z < 200; z++) {
                Optional<String> alone = PlacerSite.pick(column(2, 0, 0), List.of(gold), PARAMS, 42L, x, z);
                Optional<String> both = PlacerSite.pick(column(2, 0, 0), List.of(truesilver, gold), PARAMS, 42L, x, z);
                assertEquals(alone.isPresent(), both.equals(Optional.of("gold")));
                golds += both.equals(Optional.of("gold")) ? 1 : 0;
                truesilvers += both.equals(Optional.of("truesilver")) ? 1 : 0;
            }
        }
        assertEquals(0.25, golds / 40000.0, 0.02);
        assertEquals(0.025, truesilvers / 40000.0, 0.005);
    }

    @Test
    void depthStaysWithinSetting() {
        for (int x = 0; x < 200; x++) {
            int depth = PlacerSite.depth(42L, x, 0, PARAMS);
            assertTrue(depth >= 1 && depth <= PARAMS.depth(), Integer.toString(depth));
        }
    }
}
