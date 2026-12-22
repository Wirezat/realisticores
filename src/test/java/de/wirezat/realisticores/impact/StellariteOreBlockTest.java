package de.wirezat.realisticores.impact;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModItems;
import net.minecraft.SharedConstants;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class StellariteOreBlockTest {
    private static HolderLookup.Provider registries;

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        registries = VanillaRegistries.createLookup();
    }

    @Test
    void plainPickaxeSetsStellariteOff() {
        assertTrue(StellariteOreBlock.explodes(new ItemStack(Items.IRON_PICKAXE), registries));
    }

    @Test
    void silkTouchKeepsStellariteQuiet() {
        ItemStack tool = new ItemStack(Items.IRON_PICKAXE);
        tool.enchant(registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.SILK_TOUCH), 1);
        assertFalse(StellariteOreBlock.explodes(tool, registries));
    }

    @Test
    void unobtainiumEntityFloats() {
        ItemStack stack = new ItemStack(ModItems.RAW_UNOBTAINIUM.get());
        Entity dropped = new ItemEntity(null, 0, 0, 0, stack, 0.1, 0.2, 0.1);
        Entity entity = ModItems.RAW_UNOBTAINIUM.get().createEntity(null, dropped, stack);
        assertNotNull(entity);
        assertTrue(entity.isNoGravity());
        assertEquals(0.0, entity.getDeltaMovement().y);
    }
}
