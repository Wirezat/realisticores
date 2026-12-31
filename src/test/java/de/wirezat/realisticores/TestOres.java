package de.wirezat.realisticores;

import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.DepositSwitch;
import de.wirezat.realisticores.ore.Mineral;
import de.wirezat.realisticores.ore.OreDefinition;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/** Resolves the minerals of a deposit for carver tests, with every ore switched on. */
public final class TestOres {
    private TestOres() {
    }

    /**
     * Gives the minerals a deposit places while all its ores are switched on.
     *
     * @param deposit deposit id
     * @return the resolved minerals
     */
    public static List<ActiveMineral> minerals(String deposit) {
        return minerals(deposit, Set.of());
    }

    /**
     * Gives the minerals a deposit places while some of its ores are switched off.
     *
     * @param deposit deposit id
     * @param off ores switched off in the config
     * @return the resolved minerals, switched-off ores replaced or left out
     */
    public static List<ActiveMineral> minerals(String deposit, Set<String> off) {
        return resolved(deposit, off).minerals(deposit);
    }

    /**
     * Resolves the config of one deposit while some of its ores are switched off.
     *
     * @param deposit deposit id
     * @param off ores switched off in the config
     * @return the resolved config with only this deposit switched on
     */
    public static OreConfig.Resolved resolved(String deposit, Set<String> off) {
        DepositSwitch on = new DepositSwitch(true, OreConfig.registry().deposits().get(deposit).minerals().stream()
                .map(Mineral::ore).filter(ore -> !off.contains(ore)).collect(Collectors.toSet()));
        return OreConfig.resolve(OreConfig.registry(), List.of(), List.of(), List.of(), Map.of(deposit, on),
                List.of());
    }

    /**
     * Names the fantasy ores.
     *
     * @return ids of all ores marked as fantasy in the shipped data
     */
    public static Set<String> fantasy() {
        return OreConfig.registry().ores().values().stream().filter(OreDefinition::fantasy).map(OreDefinition::id)
                .collect(Collectors.toSet());
    }
}
