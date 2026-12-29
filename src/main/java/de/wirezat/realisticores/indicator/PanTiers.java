package de.wirezat.realisticores.indicator;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;

/** Tool tiers of the alloy pans, between stone and diamond. */
public final class PanTiers {
    public static final TagKey<Item> BRONZE_INGOTS = ingots("bronze");
    public static final TagKey<Item> STEEL_INGOTS = ingots("steel");

    public static final Tier BRONZE = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 200, 5.0F, 2.0F, 12,
            () -> Ingredient.of(BRONZE_INGOTS));
    public static final Tier STEEL = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 500, 7.0F, 2.0F, 12,
            () -> Ingredient.of(STEEL_INGOTS));

    private PanTiers() {
    }

    /**
     * Names the common tag of an ingot.
     *
     * @param metal path of the metal, for example bronze
     * @return the tag
     */
    private static TagKey<Item> ingots(String metal) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/" + metal));
    }
}
