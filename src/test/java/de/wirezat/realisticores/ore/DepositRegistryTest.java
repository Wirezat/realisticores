package de.wirezat.realisticores.ore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
        assertEquals(List.of("cinnabar", "stibnite", "vein_gold", "silver", "galena", "sphalerite"),
                veins.minerals().stream().map(Mineral::ore).toList());
        Mineral cinnabar = veins.minerals().get(0);
        assertEquals(List.of("VEIN_TOP", "SINTER", "BLEACHED"), cinnabar.zones());
        assertEquals(0.085, cinnabar.fraction());
        Mineral silver = veins.minerals().get(3);
        assertEquals(List.of("VEIN_BOILING", "VEIN_DEEP"), silver.zones());
        assertTrue(silver.graded() && veins.minerals().get(2).graded() && !cinnabar.graded());
        assertEquals(List.of("gold", "cinnabar", "galena"), veins.indicators().stream().map(Indicator::id).toList());
        Placer gold = indicator(veins, "gold").placer().orElseThrow();
        assertEquals(0.25, gold.share());
        assertEquals(Optional.of("vein_gold"), gold.ore());
        assertTrue(indicator(veins, "cinnabar").placer().isEmpty());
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
        assertTrue(indicator(greisen, "wolframite").placer().isEmpty());
    }
}
