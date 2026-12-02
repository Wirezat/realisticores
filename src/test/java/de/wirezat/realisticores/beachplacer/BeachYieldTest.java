package de.wirezat.realisticores.beachplacer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.indicator.PanItem;
import de.wirezat.realisticores.ore.ActiveMineral;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

class BeachYieldTest {
    private static ActiveMineral mineral(String ore, double fraction, boolean enabled) {
        return new ActiveMineral(ore, List.of("SWASH"), fraction, false, "realisticores:heavy_mineral_sand", enabled,
                Map.of());
    }

    @Test
    void switchedOffMineralLeavesItsShareEmpty() {
        int draws = 100_000;
        Map<String, Integer> found = BeachYield.roll(List.of(mineral("beach_ilmenite", 0.6, true),
                mineral("zircon", 0.1, false), mineral("monazite", 0.02, true)), draws, RandomSource.create(3L));
        assertFalse(found.containsKey("realisticores:zircon"));
        assertEquals(0.6, found.get("realisticores:ilmenite") / (double) draws, 0.01);
        assertEquals(0.02, found.get("realisticores:monazite") / (double) draws, 0.002);
    }

    @Test
    void washingUsesUpTheSandEvenWithSilkTouch() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        assertFalse(PanItem.keepsBlock(ModBlocks.HEAVY_MINERAL_SAND.get().defaultBlockState(), true));
    }
}
