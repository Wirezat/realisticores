package de.wirezat.realisticores.book;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.ore.Deposit;
import de.wirezat.realisticores.ore.DepositRegistry;
import de.wirezat.realisticores.ore.DepositSwitch;
import de.wirezat.realisticores.ore.Mineral;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class VisibilityTest {
    private static DepositSwitch withoutCassiteriteAndCraters(Deposit deposit) {
        Set<String> ores = deposit.minerals().stream().map(Mineral::ore)
                .filter(ore -> !deposit.id().equals("granite_greisen") || !ore.equals("cassiterite"))
                .collect(Collectors.toSet());
        return new DepositSwitch(!deposit.id().equals("impact_crater"), ores);
    }

    @Test
    void switchedOffOresAndDepositsAreHidden() {
        DepositRegistry registry = DepositRegistry.load();
        Map<String, DepositSwitch> switches = registry.deposits().values().stream()
                .collect(Collectors.toMap(Deposit::id, VisibilityTest::withoutCassiteriteAndCraters));
        Visibility visibility = Visibility.of(OreConfig.resolve(registry, List.of(), List.of(), List.of(), switches,
                List.of(), mod -> true));
        assertFalse(visibility.ores().get("granite_greisen").contains("cassiterite"));
        assertFalse(visibility.grains().get("granite_greisen").contains("cassiterite"));
        assertTrue(visibility.ores().get("granite_greisen").contains("wolframite"));
        assertFalse(visibility.deposits().contains("impact_crater"));
        assertFalse(visibility.deposits().contains("ley_line"));
    }
}
