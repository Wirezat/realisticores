package de.wirezat.realisticores.ore;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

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
}
