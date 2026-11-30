package de.wirezat.realisticores;

import java.util.List;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;

/**
 * Lets villagers buy the mod's minerals: natural diamonds where synthetic ones are bought, raw silver where gold
 * ingots are.
 */
public final class MineralTrades {
    private static final int MAX_USES = 12;
    private static final List<Trade> TRADES = List.of(
            new Trade(VillagerProfession.ARMORER, ModItems.NATURAL_DIAMOND, 3, 1, 20),
            new Trade(VillagerProfession.TOOLSMITH, ModItems.NATURAL_DIAMOND, 4, 1, 30),
            new Trade(VillagerProfession.WEAPONSMITH, ModItems.NATURAL_DIAMOND, 4, 1, 30),
            new Trade(VillagerProfession.CLERIC, ModItems.RAW_SILVER, 2, 3, 10));

    private MineralTrades() {
    }

    private record Trade(VillagerProfession profession, ItemLike item, int level, int count, int experience) {
    }

    /**
     * Adds the mineral trades of the profession in the event.
     *
     * @param event the villager trades event
     */
    public static void onTrades(VillagerTradesEvent event) {
        for (Trade trade : TRADES) {
            if (trade.profession() == event.getType()) {
                event.getTrades().get(trade.level()).add(new VillagerTrades.EmeraldForItems(
                        trade.item(), trade.count(), MAX_USES, trade.experience()));
            }
        }
    }
}
