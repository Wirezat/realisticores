package de.wirezat.realisticores.advancement;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.impact.ImpactCrater;
import de.wirezat.realisticores.ley.LeyLineDeposit;
import de.wirezat.realisticores.ophiolite.Ophiolite;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.Deposit;
import de.wirezat.realisticores.ore.Mineral;
import de.wirezat.realisticores.ore.OreDefinition;
import de.wirezat.realisticores.survey.SurveyMaps;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.world.level.block.Block;

/** Tells which mined blocks prove that a player found a deposit. */
public final class DepositFinds {
    private static final Map<Block, Optional<String>> OWNERS = new ConcurrentHashMap<>();
    private static final Map<Block, Set<String>> ORES = new ConcurrentHashMap<>();

    private DepositFinds() {
    }

    /**
     * Lists the blocks that prove one deposit, whatever the config says.
     *
     * @param depositId id of the deposit
     * @return ore blocks only this deposit places, for ley lines also ley stone, for ophiolite only serpentinite
     */
    public static Set<Block> blocks(String depositId) {
        if (depositId.equals(Ophiolite.ID)) {
            return Set.of(ModBlocks.SERPENTINITE.get());
        }
        Map<String, Deposit> deposits = OreConfig.registry().deposits();
        Set<Block> blocks = oreBlocks(deposits.get(depositId));
        deposits.values().stream().filter(other -> !other.id().equals(depositId))
                .forEach(other -> blocks.removeAll(oreBlocks(other)));
        if (depositId.equals(LeyLineDeposit.ID)) {
            blocks.add(ModBlocks.LEY_STONE.get());
        }
        return blocks;
    }

    /**
     * Finds the deposit a block proves, whatever the config says.
     *
     * @param block the block
     * @return deposit id, empty for a block that proves none
     */
    public static Optional<String> depositOf(Block block) {
        return OWNERS.computeIfAbsent(block, key -> OreConfig.registry().deposits().keySet().stream()
                .filter(id -> blocks(id).contains(key)).findFirst());
    }

    /**
     * Lists the ores a block belongs to.
     *
     * @param block the block
     * @return ids of the ores with this block in any zone of any deposit or found as this block
     */
    public static Set<String> ores(Block block) {
        return ORES.computeIfAbsent(block, key -> OreConfig.registry().deposits().values().stream()
                .flatMap(deposit -> deposit.minerals().stream())
                .filter(mineral -> oreBlocks(mineral).anyMatch(key::equals)).map(Mineral::ore)
                .collect(Collectors.toUnmodifiableSet()));
    }

    /**
     * Tells whether a deposit places blocks that prove it.
     *
     * @param resolved the resolved config
     * @param depositId id of the deposit
     * @return false while the deposit is off or none of its own ores is placed, as for ley lines without fantasy mods
     */
    static boolean findable(OreConfig.Resolved resolved, String depositId) {
        Set<Block> proofs = blocks(depositId);
        return resolved.active(depositId) && (depositId.equals(Ophiolite.ID) || resolved.minerals(depositId).stream()
                .flatMap(mineral -> mineral.zones().stream().map(mineral::blockFor)).map(BlockIds::block)
                .flatMap(Optional::stream).anyMatch(proofs::contains));
    }

    /**
     * Lists the deposits of the collection that do not occur in this world.
     *
     * @param active tells whether a deposit can be found, by id
     * @return ids of the missing deposits, with the ley lines if the impact craters are missing; empty if all are
     */
    static Set<String> missing(Predicate<String> active) {
        Set<String> missing = SurveyMaps.ALL.stream().map(SurveyMaps.Entry::depositId)
                .filter(id -> !active.test(id) || id.equals(LeyLineDeposit.ID) && !active.test(ImpactCrater.ID))
                .collect(Collectors.toSet());
        return missing.size() == SurveyMaps.ALL.size() ? Set.of() : missing;
    }

    /**
     * Lists the ore blocks of a deposit.
     *
     * @param deposit the deposit
     * @return the block of every ore in every zone and the blocks found with the ore
     */
    private static Set<Block> oreBlocks(Deposit deposit) {
        return deposit.minerals().stream().flatMap(DepositFinds::oreBlocks)
                .collect(Collectors.toCollection(LinkedHashSet::new));
    }

    /**
     * Lists the blocks of one ore of a deposit.
     *
     * @param mineral the ore in its deposit
     * @return its block in every zone and the blocks found with it
     */
    private static Stream<Block> oreBlocks(Mineral mineral) {
        OreDefinition ore = OreConfig.registry().ores().get(mineral.ore());
        return Stream.concat(mineral.zones().stream().map(zone -> mineral.zoneBlocks().getOrDefault(zone, ore.block())),
                ore.finds().stream()).map(BlockIds::block).flatMap(Optional::stream);
    }
}
