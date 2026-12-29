package de.wirezat.realisticores.indicator;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModItems;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tiers;
import net.neoforged.neoforge.capabilities.Capabilities;
import org.junit.jupiter.api.Test;

class PanTierTest {
    @Test
    void washTimeFollowsTheTier() {
        assertEquals(180, PanItem.washTicks(Tiers.WOOD, 0));
        assertEquals(90, PanItem.washTicks(Tiers.STONE, 0));
        assertEquals(72, PanItem.washTicks(PanTiers.BRONZE, 0));
        assertEquals(60, PanItem.washTicks(Tiers.IRON, 0));
        assertEquals(51, PanItem.washTicks(PanTiers.STEEL, 0));
        assertEquals(30, PanItem.washTicks(Tiers.GOLD, 0));
        assertEquals(45, PanItem.washTicks(Tiers.DIAMOND, 0));
        assertEquals(40, PanItem.washTicks(Tiers.NETHERITE, 0));
    }

    @Test
    void efficiencyTakesASixthPerLevelDownToHalfASecond() {
        assertEquals(150, PanItem.washTicks(Tiers.WOOD, 1));
        assertEquals(50, PanItem.washTicks(Tiers.IRON, 1));
        assertEquals(10, PanItem.washTicks(Tiers.IRON, 5));
        assertEquals(10, PanItem.washTicks(Tiers.GOLD, 5));
        assertEquals(10, PanItem.washTicks(Tiers.IRON, 10));
    }

    @Test
    void ironPanWearsOutAndStartsUndamaged() {
        ItemStack pan = new ItemStack(ModItems.IRON_PAN.get());
        assertEquals(250, pan.getMaxDamage());
        assertEquals(0, pan.getDamageValue());
    }

    @Test
    void everyPanLastsAsLongAsItsTier() {
        assertEquals(List.of("59/15", "131/5", "200/12", "250/14", "500/12", "32/22", "1561/10", "2031/15"),
                ModItems.PANS.stream().map(pan -> new ItemStack(pan.get()))
                        .map(pan -> pan.getMaxDamage() + "/" + pan.getEnchantmentValue()).toList());
    }

    @Test
    void everyPanHoldsWater() {
        ModItems.PANS.forEach(pan ->
                assertNotNull(new ItemStack(pan.get()).getCapability(Capabilities.FluidHandler.ITEM), pan.toString()));
    }

    @Test
    void panDoesNotPourIntoAnotherPan() {
        ItemStack full = new ItemStack(ModItems.IRON_PAN.get());
        PanItem.pour(full, new ItemStack(Items.WATER_BUCKET));
        ItemStack empty = new ItemStack(ModItems.IRON_PAN.get());
        assertTrue(PanItem.pour(empty, full).isEmpty());
        assertEquals(1000, PanItem.water(full));
        assertEquals(0, PanItem.water(empty));
    }
}
