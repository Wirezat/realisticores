package de.wirezat.realisticores;

import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.DepositSwitch;
import de.wirezat.realisticores.ore.Mineral;
import java.util.List;
import java.util.Map;
import java.util.Set;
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
        return minerals(deposit, modLoaded, Set.of());
    }

    /**
     * Gives the minerals a deposit places while some of its ores are switched off.
     *
     * @param deposit deposit id
     * @param modLoaded tells whether a mod id is loaded
     * @param off ores switched off in the config
     * @return the resolved minerals, switched-off ores replaced or left out
     */
    public static List<ActiveMineral> minerals(String deposit, Predicate<String> modLoaded, Set<String> off) {
        return resolved(deposit, modLoaded, off).minerals(deposit);
    }

    /**
     * Resolves the config of one deposit while some of its ores are switched off.
     *
     * @param deposit deposit id
     * @param modLoaded tells whether a mod id is loaded
     * @param off ores switched off in the config
     * @return the resolved config with only this deposit switched on
     */
    public static OreConfig.Resolved resolved(String deposit, Predicate<String> modLoaded, Set<String> off) {
        DepositSwitch on = new DepositSwitch(true, OreConfig.registry().deposits().get(deposit).minerals().stream()
                .map(Mineral::ore).filter(ore -> !off.contains(ore)).collect(Collectors.toSet()));
        return OreConfig.resolve(OreConfig.registry(), List.of(), List.of(), List.of(), Map.of(deposit, on),
                List.of(), modLoaded);
    }
}
