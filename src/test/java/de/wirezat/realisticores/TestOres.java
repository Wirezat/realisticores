package de.wirezat.realisticores;

import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.DepositSwitch;
import de.wirezat.realisticores.ore.Mineral;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/** Resolves the minerals of a deposit for carver tests, with every ore switched on. */
public final class TestOres {
    private TestOres() {
    }

    /**
     * Gives the minerals a deposit places while all its ores are switched on.
     *
     * @param deposit deposit id
     * @param modLoaded tells whether a mod id is loaded
     * @return the resolved minerals, ores of missing mods replaced or left out like switched off ones
     */
    public static List<ActiveMineral> minerals(String deposit, Predicate<String> modLoaded) {
        DepositSwitch on = new DepositSwitch(true, OreConfig.registry().deposits().get(deposit).minerals().stream()
                .map(Mineral::ore).collect(Collectors.toSet()));
        return OreConfig.resolve(OreConfig.registry(), List.of(), List.of(), List.of(), Map.of(deposit, on),
                List.of(), modLoaded).minerals(deposit);
    }
}
