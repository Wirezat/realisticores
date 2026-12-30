package de.wirezat.realisticores.ore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class DepositRegistryTest {
    private static Indicator indicator(Deposit deposit, String id) {
        return deposit.indicators().stream().filter(indicator -> indicator.id().equals(id)).findFirst()
                .orElseThrow();
    }

    @Test
    void readsPlacerOfGoldAndDiamond() {
        DepositRegistry registry = DepositRegistry.load();
        Deposit porphyry = registry.deposits().get("porphyry_copper");
        Placer gold = indicator(porphyry, "gold").placer().orElseThrow();
        assertEquals(0.25, gold.share());
        assertEquals(2, gold.minYield());
        assertEquals(5, gold.maxYield());
        Indicator diamond = indicator(registry.deposits().get("kimberlite_pipe"), "diamond");
        assertEquals("realisticores:natural_diamond", diamond.item());
        assertEquals(0.02, diamond.peak());
        assertEquals(Optional.of("diamond"), diamond.placer().orElseThrow().ore());
        assertTrue(indicator(porphyry, "chalcopyrite").placer().isEmpty());
    }

    @Test
    void readsOreVeins() {
        Deposit veins = DepositRegistry.load().deposits().get("ore_veins");
        assertEquals(List.of("cinnabar", "stibnite", "vein_gold", "silver", "truesilver", "galena", "sphalerite"),
                veins.minerals().stream().map(Mineral::ore).toList());
        Mineral cinnabar = veins.minerals().get(0);
        assertEquals(List.of("VEIN_TOP", "SINTER", "BLEACHED"), cinnabar.zones());
        assertEquals(0.0047, cinnabar.fraction());
        Mineral silver = veins.minerals().get(3);
        assertEquals(List.of("VEIN_BOILING", "VEIN_DEEP"), silver.zones());
        assertTrue(silver.graded() && veins.minerals().get(2).graded() && !cinnabar.graded());
        assertEquals(List.of("gold", "truesilver", "cinnabar", "galena"),
                veins.indicators().stream().map(Indicator::id).toList());
        Placer gold = indicator(veins, "gold").placer().orElseThrow();
        assertEquals(0.25, gold.share());
        assertEquals(Optional.of("vein_gold"), gold.ore());
        assertEquals(new Placer(0.05, 1, 3, Optional.of("cinnabar")),
                indicator(veins, "cinnabar").placer().orElseThrow());
    }

    @Test
    void goldPlacersOfBothDepositsWashAlike() {
        DepositRegistry registry = DepositRegistry.load();
        Placer porphyry = indicator(registry.deposits().get("porphyry_copper"), "gold").placer().orElseThrow();
        Placer veins = indicator(registry.deposits().get("ore_veins"), "gold").placer().orElseThrow();
        assertEquals(porphyry.minYield(), veins.minYield());
        assertEquals(porphyry.maxYield(), veins.maxYield());
    }

    @Test
    void chromitePlacersOfAllDepositsWashAlike() {
        DepositRegistry registry = DepositRegistry.load();
        for (String deposit : List.of("mafic_intrusion", "ophiolite", "kimberlite_pipe")) {
            Placer chromite = indicator(registry.deposits().get(deposit), "chromite").placer().orElseThrow();
            assertEquals(1, chromite.minYield(), deposit);
            assertEquals(3, chromite.maxYield(), deposit);
        }
    }

    @Test
    void readsGraniteGreisen() {
        Deposit greisen = DepositRegistry.load().deposits().get("granite_greisen");
        Mineral cassiterite = greisen.minerals().stream().filter(m -> m.ore().equals("cassiterite")).findFirst()
                .orElseThrow();
        assertEquals(List.of("GREISEN", "VEIN", "SKARN"), cassiterite.zones());
        assertEquals(0.06, cassiterite.fraction());
        assertTrue(cassiterite.graded());
        assertEquals(List.of("MARBLE"), greisen.minerals().stream().filter(m -> m.ore().equals("lapis"))
                .findFirst().orElseThrow().zones());
        assertEquals(List.of("cassiterite", "topaz", "wolframite"),
                greisen.indicators().stream().map(Indicator::id).toList());
        Placer tin = indicator(greisen, "cassiterite").placer().orElseThrow();
        assertEquals(0.4, tin.share());
        assertEquals(Optional.of("cassiterite"), tin.ore());
        assertEquals(0.05, indicator(greisen, "topaz").placer().orElseThrow().share());
        assertEquals(new Placer(0.2, 1, 2, Optional.of("wolframite")),
                indicator(greisen, "wolframite").placer().orElseThrow());
    }

    @Test
    void readsPanLooks() {
        DepositRegistry registry = DepositRegistry.load();
        Look gold = indicator(registry.deposits().get("ore_veins"), "gold").look().orElseThrow();
        assertEquals(new Look(true, List.of("gold_angular", "gold_rounded", "gold_flaky")), gold);
        assertEquals(gold, indicator(registry.deposits().get("porphyry_copper"), "gold").look().orElseThrow());
        assertEquals(new Look(true, List.of("cassiterite_angular", "cassiterite_rounded")),
                indicator(registry.deposits().get("granite_greisen"), "cassiterite").look().orElseThrow());
        assertEquals(new Look(false, List.of("pyrope_pale", "pyrope_brown", "pyrope", "pyrope_violet")),
                indicator(registry.deposits().get("kimberlite_pipe"), "pyrope").look().orElseThrow());
        assertTrue(indicator(registry.deposits().get("ore_veins"), "galena").look().isEmpty());
    }

    @Test
    void brokenLookFailsToLoad() {
        for (String look : List.of("{\"by\": \"colour\", \"sprites\": [\"a\"]}",
                "{\"by\": \"way\", \"sprites\": []}",
                "{\"by\": \"grade\", \"sprites\": [\"a\", \"b\", \"c\"]}", "{\"by\": \"way\"}")) {
            String indicator = "{\"id\": \"gold\", \"look\": " + look + "}";
            IllegalArgumentException e = assertThrows(IllegalArgumentException.class,
                    () -> DepositRegistry.look(JsonParser.parseString(indicator).getAsJsonObject()));
            assertTrue(e.getMessage().contains("gold"));
        }
    }
}
