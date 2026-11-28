package de.wirezat.realisticores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.bogiron.BogIronDeposit;
import de.wirezat.realisticores.coal.CoalBasin;
import de.wirezat.realisticores.kimberlite.KimberlitePipe;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.DepositRegistry;
import de.wirezat.realisticores.ore.DepositSwitch;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.api.Test;

class OreConfigTest {
    private static OreConfig.Resolved resolve(Map<String, DepositSwitch> switches) {
        return OreConfig.resolve(DepositRegistry.load(), List.of(), switches, List.of(), Map.of(),
                Map.of(CoalBasin.ID, Map.of("coal", "minecraft:stone")));
    }

    @Test
    void depositIsOnWithoutAnyOfItsOres() {
        OreConfig.Resolved resolved = resolve(Map.of(CoalBasin.ID, new DepositSwitch(true, Set.of())));
        assertTrue(resolved.active(CoalBasin.ID));
        assertTrue(resolved.minerals(CoalBasin.ID).stream().noneMatch(ActiveMineral::enabled));
    }

    @Test
    void depositThatIsOffDoesNotExist() {
        OreConfig.Resolved resolved = resolve(Map.of(KimberlitePipe.ID,
                new DepositSwitch(false, Set.of("diamond", "peridot"))));
        assertFalse(resolved.active(KimberlitePipe.ID));
        assertEquals(List.of(), resolved.minerals(KimberlitePipe.ID));
    }

    @Test
    void oreSwitchesArePerDeposit() {
        OreConfig.Resolved resolved = resolve(Map.of(CoalBasin.ID, new DepositSwitch(true, Set.of("siderite")),
                BogIronDeposit.ID, new DepositSwitch(true, Set.of("bog_iron"))));
        assertTrue(resolved.minerals(CoalBasin.ID).stream()
                .anyMatch(mineral -> mineral.ore().equals("siderite") && mineral.enabled()));
        assertTrue(resolved.minerals(BogIronDeposit.ID).stream()
                .noneMatch(mineral -> mineral.ore().equals("siderite") && mineral.enabled()));
    }
}
