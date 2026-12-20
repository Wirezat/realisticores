package de.wirezat.realisticores.veins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.greisen.DomeGrade;
import de.wirezat.realisticores.indicator.IndicatorLook;
import de.wirezat.realisticores.indicator.PlumePath;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.DepositRegistry;
import de.wirezat.realisticores.ore.DepositSetup;
import de.wirezat.realisticores.worldgen.VeinBody;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class VeinCarverTest {
    private static final int ROLLS = 40_000;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static List<ActiveMineral> on(Set<String> ores) {
        DepositRegistry registry = DepositRegistry.load();
        return DepositSetup.activeMinerals(registry.deposits().get(OreVeins.ID), registry, ores, Map.of());
    }

    private static List<ActiveMineral> allOn() {
        return on(DepositRegistry.load().deposits().get(OreVeins.ID).minerals().stream().map(m -> m.ore())
                .collect(Collectors.toSet()));
    }

    private static District district(double grade) {
        return new District(0, 0, 100, 75, 0.0, grade, 9L);
    }

    private static int hits(String ore, Zone zone, double grade, double shoot) {
        return hits(ore, zone, grade, shoot, VeinShape.BOILING_DEPTH + 20);
    }

    private static int hits(String ore, Zone zone, double grade, double shoot, int depth) {
        List<VeinCarver.OreBlock> ores = VeinCarver.oreBlocks(on(Set.of(ore))).get(zone);
        int hits = 0;
        for (int i = 0; i < ROLLS; i++) {
            hits += VeinCarver.ore(3L, district(grade), ores, zone, shoot, depth, i, i % 97, i * 7) != null ? 1 : 0;
        }
        return hits;
    }

    @Test
    void oresFollowZones() {
        Map<Zone, List<VeinCarver.OreBlock>> ores = VeinCarver.oreBlocks(allOn());
        Map<Zone, Set<String>> expected = Map.of(
                Zone.VEIN_TOP, Set.of("cinnabar", "stibnite"),
                Zone.VEIN_BOILING, Set.of("vein_gold", "silver"),
                Zone.VEIN_DEEP, Set.of("truesilver", "galena", "sphalerite", "silver"),
                Zone.SINTER, Set.of("cinnabar"),
                Zone.BLEACHED, Set.of("cinnabar"),
                Zone.ANDESITE, Set.of());
        for (Zone zone : Zone.values()) {
            assertEquals(expected.get(zone), ores.get(zone).stream().map(ore -> ore.mineral().ore())
                    .collect(Collectors.toSet()), zone.name());
        }
    }

    @Test
    void cinnabarSharesPerZone() {
        assertEquals(0.0047, hits("cinnabar", Zone.VEIN_TOP, 1.0, 1.0) / (double) ROLLS, 0.001);
        assertEquals(0.0028, hits("cinnabar", Zone.SINTER, 1.0, 1.0) / (double) ROLLS, 0.0008);
        assertEquals(0.00094, hits("cinnabar", Zone.BLEACHED, 1.0, 1.0) / (double) ROLLS, 0.0005);
        assertEquals(0.013, hits("silver", Zone.VEIN_DEEP, 1.0, 1.0) / (double) ROLLS, 0.003);
    }

    @Test
    void gradeOnlyForGoldAndSilver() {
        assertEquals(hits("cinnabar", Zone.VEIN_TOP, DomeGrade.BARREN, 1.0),
                hits("cinnabar", Zone.VEIN_TOP, DomeGrade.RICH, 1.0));
        assertTrue(hits("vein_gold", Zone.VEIN_BOILING, DomeGrade.RICH, 1.0)
                > 5 * hits("vein_gold", Zone.VEIN_BOILING, DomeGrade.BARREN, 1.0));
        assertTrue(hits("silver", Zone.VEIN_DEEP, DomeGrade.RICH, 1.0)
                > 5 * hits("silver", Zone.VEIN_DEEP, DomeGrade.BARREN, 1.0));
    }

    @Test
    void shootsScaleTheShare() {
        double rich = hits("galena", Zone.VEIN_DEEP, 1.0, VeinBody.RICH);
        double plain = hits("galena", Zone.VEIN_DEEP, 1.0, 1.0);
        assertEquals(VeinBody.RICH, rich / plain, 0.25);
    }

    @Test
    void truesilverGetsRicherWithDepth() {
        assertEquals(0.0, VeinCarver.deepening(VeinShape.BOILING_DEPTH));
        assertEquals(1.0, VeinCarver.deepening(VeinShape.BOILING_DEPTH + 20), 1e-9);
        assertEquals(2.0, VeinCarver.deepening(VeinShape.BOILING_DEPTH + 80));
        int boiling = VeinShape.BOILING_DEPTH;
        assertEquals(0, hits("truesilver", Zone.VEIN_DEEP, 1.0, 1.0, boiling));
        assertEquals(2.0, hits("truesilver", Zone.VEIN_DEEP, 1.0, 1.0, boiling + 80)
                / (double) hits("truesilver", Zone.VEIN_DEEP, 1.0, 1.0, boiling + 20), 0.3);
    }

    @Test
    void missingModLeavesTheVeinQuartz() {
        assertTrue(VeinCarver.oreBlocks(TestOres.minerals(OreVeins.ID, mod -> true)).get(Zone.VEIN_DEEP).stream()
                .anyMatch(ore -> ore.mineral().ore().equals("truesilver")));
        assertTrue(VeinCarver.oreBlocks(TestOres.minerals(OreVeins.ID, mod -> false)).get(Zone.VEIN_DEEP).stream()
                .noneMatch(ore -> ore.mineral().ore().equals("truesilver")));
    }

    @Test
    void switchedOffOreLeavesTheHost() {
        for (int i = 0; i < 1000; i++) {
            assertNull(VeinCarver.ore(5L, district(1.0), List.of(), Zone.SINTER, 1.0, 0, i, 70, i * 3));
        }
    }

    @Test
    void basinsKeepWaterOnlyWhereHeldOnEverySide() {
        int[] floor = new int[256];
        Arrays.fill(floor, 80);
        assertEquals(2, VeinCarver.basinWater(floor, 2, 5, 5));
        assertEquals(1, VeinCarver.basinWater(floor, 1, 6, 5));
        assertEquals(0, VeinCarver.basinWater(floor, 2, 0, 5));
        assertEquals(0, VeinCarver.basinWater(floor, 2, 5, 15));
        floor[6 * 16 + 5] = 79;
        assertEquals(0, VeinCarver.basinWater(floor, 2, 5, 5));
    }

    @Test
    void goldShowsTheWayNotTheGrade() {
        assertEquals(new IndicatorLook("gold", "gold_angular"), look(DomeGrade.RICH, 0));
        assertEquals(new IndicatorLook("gold", "gold_angular"), look(DomeGrade.BARREN, 0));
        assertEquals(new IndicatorLook("gold", "gold_rounded"), look(DomeGrade.RICH, 150));
    }

    private static IndicatorLook look(double grade, int x) {
        PlumePath<District> path = new PlumePath<>(district(grade), new double[] {0.0, 1000.0},
                new double[] {0.0, 0.0}, new double[] {0.0, 1000.0}, 1.0);
        return VeinIndicators.combine(List.of(path), VeinParams.defaults().plume(), 5L, x, 0).look();
    }
}
