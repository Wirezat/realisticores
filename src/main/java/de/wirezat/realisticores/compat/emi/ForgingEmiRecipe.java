package de.wirezat.realisticores.compat.emi;

import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;

/** EMI view of forging one item into another on the anvil. */
public class ForgingEmiRecipe extends BasicEmiRecipe {
    /**
     * Creates the view.
     *
     * @param id recipe id
     * @param input item in the left slot
     * @param result item it is forged into
     */
    public ForgingEmiRecipe(ResourceLocation id, Item input, Item result) {
        super(VanillaEmiRecipeCategories.ANVIL_REPAIRING, id, 125, 18);
        inputs.add(EmiStack.of(input));
        outputs.add(EmiStack.of(result));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        widgets.addSlot(inputs.getFirst(), 0, 0);
        widgets.addTexture(EmiTexture.EMPTY_ARROW, 50, 1);
        widgets.addSlot(outputs.getFirst(), 107, 0).recipeContext(this);
    }
}
