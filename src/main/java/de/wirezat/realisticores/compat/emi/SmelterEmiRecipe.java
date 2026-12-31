package de.wirezat.realisticores.compat.emi;

import de.wirezat.realisticores.smelter.SmelterBlockEntity;
import de.wirezat.realisticores.smelter.SmelterRecipe;
import de.wirezat.realisticores.smelter.StarRule;
import de.wirezat.realisticores.smelter.Station;
import dev.emi.emi.api.recipe.BasicEmiRecipe;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.render.EmiTexture;
import dev.emi.emi.api.stack.EmiIngredient;
import dev.emi.emi.api.stack.EmiStack;
import dev.emi.emi.api.widget.SlotWidget;
import dev.emi.emi.api.widget.WidgetHolder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** EMI view of one smelter recipe. */
public class SmelterEmiRecipe extends BasicEmiRecipe {
    private final int time;
    private final StarRule star;
    private final EmiIngredient fuel;

    /**
     * Creates the view.
     *
     * @param category EMI category of the furnace
     * @param id recipe id
     * @param recipe the smelter recipe
     */
    public SmelterEmiRecipe(EmiRecipeCategory category, ResourceLocation id, SmelterRecipe recipe) {
        super(category, id, 104, 40);
        this.time = recipe.time();
        this.star = recipe.star();
        this.fuel = recipe.station() == Station.PHLEGETHON_FORGE
                ? EmiIngredient.of(SmelterBlockEntity.PHLEGETHON_FUEL) : EmiStack.EMPTY;
        inputs.add(ingredient(recipe.primary()));
        recipe.secondary().ifPresent(secondary -> inputs.add(ingredient(secondary)));
        if (star.needed()) {
            catalysts.add(EmiStack.of(Items.NETHER_STAR));
        }
        outputs.add(EmiStack.of(recipe.result()));
        if (!recipe.byproduct().isEmpty()) {
            outputs.add(EmiStack.of(recipe.byproduct()));
        }
    }

    /**
     * Converts an input with its count.
     *
     * @param ingredient ingredient and count of one run
     * @return the EMI ingredient
     */
    private static EmiIngredient ingredient(SizedIngredient ingredient) {
        return EmiIngredient.of(ingredient.ingredient(), ingredient.count());
    }

    @Override
    public void addWidgets(WidgetHolder widgets) {
        for (int index = 0; index < inputs.size(); index++) {
            widgets.addSlot(inputs.get(index), index * 20, 0);
        }
        for (EmiIngredient catalyst : catalysts) {
            widgets.addSlot(catalyst, 32, 20).catalyst(true);
        }
        if (!fuel.isEmpty()) {
            widgets.addSlot(fuel, 0, 20);
        }
        int flame = fuel.isEmpty() ? 12 : 18;
        widgets.addTexture(EmiTexture.EMPTY_FLAME, flame, 22);
        widgets.addAnimatedTexture(EmiTexture.FULL_FLAME, flame, 22, 4000, false, true, true);
        widgets.addFillingArrow(48, 1, time * 50);
        widgets.addText(Component.translatable("gui.realisticores.smelter.time", time / 20),
                fuel.isEmpty() ? 50 : 52, 24, 0xFF404040, false);
        for (int index = 0; index < outputs.size(); index++) {
            SlotWidget slot = widgets.addSlot(outputs.get(index), 84, index * 20).recipeContext(this);
            if (index == 0) {
                star.count().ifPresent(count -> slot.appendTooltip(
                        Component.translatable("gui.realisticores.smelter.nether_star_count", count)));
            }
        }
    }
}
