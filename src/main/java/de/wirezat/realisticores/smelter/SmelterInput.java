package de.wirezat.realisticores.smelter;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

/**
 * Items offered to a smelter recipe.
 *
 * @param station furnace holding the items
 * @param primary stack in the first input slot
 * @param secondary stack in the second input slot
 */
public record SmelterInput(Station station, ItemStack primary, ItemStack secondary) implements RecipeInput {
    @Override
    public ItemStack getItem(int index) {
        return index == 0 ? primary : secondary;
    }

    @Override
    public int size() {
        return 2;
    }
}
