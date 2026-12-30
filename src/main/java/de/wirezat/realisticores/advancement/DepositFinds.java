package de.wirezat.realisticores.advancement;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.ley.LeyLineDeposit;
import de.wirezat.realisticores.ophiolite.Ophiolite;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.Deposit;
import de.wirezat.realisticores.ore.Mineral;
import de.wirezat.realisticores.ore.OreDefinition;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.world.level.block.Block;

/** Tells which mined blocks prove that a player found a deposit. */
public final class DepositFinds {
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
     * Lists the ore blocks of a deposit.
     *
     * @param deposit the deposit
     * @return the block of every ore in every zone and the blocks found with the ore
     */
    private static Set<Block> oreBlocks(Deposit deposit) {
        Set<Block> blocks = new LinkedHashSet<>();
        for (Mineral mineral : deposit.minerals()) {
            OreDefinition ore = OreConfig.registry().ores().get(mineral.ore());
            mineral.zones().stream().map(zone -> mineral.zoneBlocks().getOrDefault(zone, ore.block()))
                    .map(BlockIds::block).flatMap(Optional::stream).forEach(blocks::add);
            ore.finds().stream().map(BlockIds::block).flatMap(Optional::stream).forEach(blocks::add);
        }
        return blocks;
    }
}
