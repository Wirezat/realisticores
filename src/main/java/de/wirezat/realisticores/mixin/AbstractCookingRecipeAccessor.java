package de.wirezat.realisticores.mixin;

import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Opens the ingredient of cooking recipes. */
@Mixin(AbstractCookingRecipe.class)
public interface AbstractCookingRecipeAccessor {
    /**
     * Gives the ingredient.
     *
     * @return what the recipe cooks
     */
    @Accessor("ingredient")
    Ingredient realisticores$getIngredient();

    /**
     * Replaces the ingredient.
     *
     * @param ingredient what the recipe cooks from now on
     */
    @Mutable
    @Accessor("ingredient")
    void realisticores$setIngredient(Ingredient ingredient);
}
