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
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** EMI view of one smelter recipe. */
public class SmelterEmiRecipe extends BasicEmiRecipe {
    private final int time;
    private final StarRule star;
    private final List<EmiIngredient> ingredients;
    private final List<EmiStack> solid;
    private final EmiIngredient below;
    private final List<EmiStack> molten;

    /**
     * Creates the view.
     *
     * @param category EMI category of the furnace
     * @param id recipe id
     * @param recipe the smelter recipe
     */
    public SmelterEmiRecipe(EmiRecipeCategory category, ResourceLocation id, SmelterRecipe recipe) {
        super(category, id, 124, 40);
        this.time = recipe.time();
        this.star = recipe.star();
        EmiIngredient liquid = recipe.primaryMolten().map(sized -> EmiIngredient.of(Arrays.stream(sized.getFluids())
                .map(stack -> EmiStack.of(stack.getFluid(), stack.getAmount())).toList())).orElse(EmiStack.EMPTY);
        this.below = recipe.station() == Station.PHLEGETHON_FORGE
                ? EmiIngredient.of(SmelterBlockEntity.PHLEGETHON_FUEL) : EmiStack.EMPTY;
        this.molten = Stream.of(recipe.result(), recipe.byproduct()).map(product -> SmelterRecipe.melt(product)
                .map(melt -> EmiStack.of(melt.metal().source().get(), melt.amount())).orElse(EmiStack.EMPTY)).toList();
        this.ingredients = Stream.concat(Stream.of(liquid), Stream.concat(Stream.of(recipe.primary()),
                recipe.secondary().stream()).map(SmelterEmiRecipe::ingredient)).filter(input -> !input.isEmpty())
                .toList();
        inputs.addAll(ingredients);
        if (star.needed()) {
            catalysts.add(EmiStack.of(Items.NETHER_STAR));
        }
        this.solid = List.of(recipe.onlyMelts() ? EmiStack.EMPTY : EmiStack.of(recipe.result()),
                EmiStack.of(recipe.byproduct()));
        Stream.of(solid, molten).flatMap(List::stream).filter(stack -> !stack.isEmpty()).forEach(outputs::add);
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
        for (int index = 0; index < ingredients.size(); index++) {
            widgets.addSlot(ingredients.get(index), index * 20, 0);
        }
        if (star.needed()) {
            widgets.addSlot(catalysts.getLast(), 32, 20).catalyst(true);
        }
        if (!below.isEmpty()) {
            widgets.addSlot(below, 0, 20);
        }
        int flame = below.isEmpty() ? 12 : 18;
        widgets.addTexture(EmiTexture.EMPTY_FLAME, flame, 22);
        widgets.addAnimatedTexture(EmiTexture.FULL_FLAME, flame, 22, 4000, false, true, true);
        widgets.addFillingArrow(48, 1, time * 50);
        widgets.addText(Component.translatable("gui.realisticores.smelter.time", time / 20),
                below.isEmpty() ? 50 : 52, 24, 0xFF404040, false);
        for (int row = 0; row < solid.size(); row++) {
            if (!solid.get(row).isEmpty()) {
                SlotWidget slot = widgets.addSlot(solid.get(row), 104, row * 20).recipeContext(this);
                if (row == 0) {
                    star.count().ifPresent(count -> slot.appendTooltip(
                            Component.translatable("gui.realisticores.smelter.nether_star_count", count)));
                }
            }
            if (!molten.get(row).isEmpty()) {
                widgets.addSlot(molten.get(row), 84, row * 20).recipeContext(this);
            }
        }
    }
}
