package de.wirezat.realisticores.smelter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

class SmelterOutputsTest {
    @Test
    void outputMustFitCompletely() {
        assertTrue(SmelterOutputs.fits(ItemStack.EMPTY, new ItemStack(Items.GOLD_NUGGET, 24)));
        assertTrue(SmelterOutputs.fits(new ItemStack(Items.GOLD_NUGGET, 40), new ItemStack(Items.GOLD_NUGGET, 24)));
        assertFalse(SmelterOutputs.fits(new ItemStack(Items.GOLD_NUGGET, 41), new ItemStack(Items.GOLD_NUGGET, 24)));
        assertFalse(SmelterOutputs.fits(new ItemStack(Items.IRON_NUGGET, 1), new ItemStack(Items.GOLD_NUGGET, 1)));
        assertTrue(SmelterOutputs.fits(new ItemStack(Items.IRON_NUGGET, 64), ItemStack.EMPTY));
    }
}
