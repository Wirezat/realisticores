package de.wirezat.realisticores.compat.emi;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.casting.Mold;
import de.wirezat.realisticores.casting.MoldRecipe;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.WidgetHolder;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;

/** EMI view of what a mold makes of a metal. */
public class CastingEmiRecipe extends BasicEmiRecipe {
    private static final int TICK_MILLIS = 50;

    private final MoldRecipe recipe;

    /**
     * Creates the view.
     *
     * @param category EMI category of casting
     * @param recipe metal and mold
     */
    public CastingEmiRecipe(EmiRecipeCategory category, MoldRecipe recipe) {
        super(category, ResourceLocation.fromNamespaceAndPath(category.getId().getNamespace(), "/casting/"
                + recipe.metal().tag() + "_" + recipe.mold().name().toLowerCase(Locale.ROOT)), 126, 32);
        this.recipe = recipe;
        inputs.add(EmiIngredient.of(recipe.metal().liquids().stream()
                .map(liquid -> EmiStack.of(liquid, recipe.mold().amount())).toList()));
        if (recipe.mold() == Mold.BUCKET) {
            inputs.add(EmiStack.of(Items.BUCKET));
        }
        catalysts.add(EmiStack.of(ModBlocks.MOLDS.get(recipe.mold())));
        outputs.add(EmiStack.of(recipe.result()));
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        for (int index = 0; index < inputs.size(); index++) {
            widgets.addSlot(inputs.get(index), index * 20, 0);
        }
        widgets.addSlot(catalysts.getFirst(), 44, 0).catalyst(true);
        widgets.addFillingArrow(70, 1, recipe.time(false) * TICK_MILLIS);
        widgets.addSlot(outputs.getFirst(), 104, 0).recipeContext(this);
        widgets.addText(recipe.timeText(Minecraft.getInstance().getLanguageManager().getJavaLocale()),
                0, 22, 0xFF404040, false);
    }
}
