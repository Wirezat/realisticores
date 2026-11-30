package de.wirezat.realisticores;

import static org.junit.jupiter.api.Assertions.assertTrue;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.RegistryAccess;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.npc.VillagerTrades;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.trading.MerchantOffer;
import net.neoforged.neoforge.event.village.VillagerTradesEvent;
import org.junit.jupiter.api.Test;

class MineralTradesTest {
    @Test
    void clericBuysRawSilverLikeGold() {
        Int2ObjectMap<List<VillagerTrades.ItemListing>> trades = new Int2ObjectOpenHashMap<>();
        for (int level = 1; level <= 5; level++) {
            trades.put(level, new ArrayList<>());
        }
        MineralTrades.onTrades(new VillagerTradesEvent(trades, VillagerProfession.CLERIC, RegistryAccess.EMPTY));
        assertTrue(trades.get(2).stream().map(listing -> listing.getOffer(null, RandomSource.create()))
                .anyMatch(MineralTradesTest::buysRawSilverLikeGold));
    }

    /**
     * Checks whether an offer buys raw silver on the terms of the cleric's gold ingot trade.
     *
     * @param offer the villager offer
     * @return true if the offer pays an emerald for three raw silver, 12 times, for 10 experience
     */
    private static boolean buysRawSilverLikeGold(MerchantOffer offer) {
        return offer.getCostA().is(ModItems.RAW_SILVER.get()) && offer.getCostA().getCount() == 3
                && offer.getResult().is(Items.EMERALD) && offer.getMaxUses() == 12 && offer.getXp() == 10;
    }
}
