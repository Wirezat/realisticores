package de.wirezat.realisticores.greisen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.DepositRegistry;
import de.wirezat.realisticores.ore.DepositSetup;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class GreisenCarverTest {
    private static final Dome DOME = new Dome(0, 0, 80, 100, 60, 35, 12, Stage.SLIGHT, true, 0.3, 1.0, 42L);

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static List<ActiveMineral> allOn() {
        DepositRegistry registry = DepositRegistry.load();
        Set<String> ores = registry.deposits().get(GraniteGreisen.ID).minerals().stream().map(m -> m.ore())
                .collect(Collectors.toSet());
        return DepositSetup.activeMinerals(registry.deposits().get(GraniteGreisen.ID), registry, ores, Map.of(),
                Map.of(), Map.of());
    }

    @Test
    void lapisOnlyInMarble() {
        Map<Zone, List<GreisenCarver.OreBlock>> ores = GreisenCarver.oreBlocks(allOn());
        for (Zone zone : Zone.values()) {
            boolean lapis = ores.get(zone).stream().anyMatch(ore -> ore.mineral().ore().equals("lapis"));
            assertEquals(zone == Zone.MARBLE, lapis, zone.name());
        }
    }

    @Test
    void switchedOffLapisLeavesMarble() {
        for (int i = 0; i < 1000; i++) {
            assertNull(GreisenCarver.ore(5L, DOME, List.of(), Zone.MARBLE, i, 20, i * 3));
        }
    }

    @Test
    void laterOresKeepTheirShare() {
        ActiveMineral first = new ActiveMineral("cassiterite", List.of("VEIN"), 0.3, false, "minecraft:stone", true,
                Map.of());
        ActiveMineral second = new ActiveMineral("arsenopyrite", List.of("VEIN"), 0.1, false, "minecraft:stone", true,
                Map.of());
        List<GreisenCarver.OreBlock> ores = List.of(
                new GreisenCarver.OreBlock(first, Blocks.STONE.defaultBlockState()),
                new GreisenCarver.OreBlock(second, Blocks.DIRT.defaultBlockState()));
        int n = 100_000;
        int dirt = 0;
        for (int i = 0; i < n; i++) {
            boolean late = GreisenCarver.ore(5L, DOME, ores, Zone.GREISEN, i, i % 97, i / 97)
                    == Blocks.DIRT.defaultBlockState();
            dirt += late ? 1 : 0;
        }
        assertTrue(Math.abs(dirt / (double) n - 0.1) < 0.01, Double.toString(dirt / (double) n));
    }
}
