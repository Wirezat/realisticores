package de.wirezat.realisticores.ore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Decides which deposits and minerals are active for a given ore selection. */
public final class DepositSetup {
    private DepositSetup() {
    }

    /**
     * Lists the minerals an active deposit places: enabled ores with their block, disabled ores with their
     * replacement.
     *
     * @param deposit the deposit
     * @param registry source of the default blocks
     * @param enabledOres ids of the ores switched on for this deposit
     * @param overrides block ids by ore id that replace the default blocks
     * @return minerals to place; ores unknown to the registry and disabled ores without replacement are skipped
     */
    public static List<ActiveMineral> activeMinerals(Deposit deposit, DepositRegistry registry,
            Set<String> enabledOres, Map<String, String> overrides) {
        List<ActiveMineral> active = new ArrayList<>();
        for (Mineral mineral : deposit.minerals()) {
            OreDefinition ore = registry.ores().get(mineral.ore());
            if (ore == null) {
                continue;
            }
            boolean enabled = enabledOres.contains(mineral.ore());
            String block = enabled ? overrides.getOrDefault(mineral.ore(), ore.block())
                    : mineral.replacement();
            if (block.isEmpty()) {
                continue;
            }
            Map<String, String> zoneBlocks = enabled && !overrides.containsKey(mineral.ore()) ? mineral.zoneBlocks()
                    : Map.of();
            active.add(new ActiveMineral(mineral.ore(), mineral.zones(), mineral.fraction(), mineral.graded(), block,
                    enabled, zoneBlocks, mineral.zoneFractions()));
        }
        return List.copyOf(active);
    }
}
