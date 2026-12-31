package de.wirezat.realisticores.smelter;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

/**
 * Items offered to a smelter recipe.
 *
 * @param station furnace holding the items
 * @param primary stack in the first input slot
 * @param secondary stack in the second input slot
 * @param netherStar whether a nether star is in the furnace
 */
public record SmelterInput(Station station, ItemStack primary, ItemStack secondary, boolean netherStar)
        implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        return index == 0 ? primary : secondary;
    }

    @Override
    public int size() {
        return 2;
    }
}
