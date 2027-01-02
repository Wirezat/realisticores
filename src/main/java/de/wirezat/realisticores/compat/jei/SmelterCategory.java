package de.wirezat.realisticores.compat.jei;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.casting.Melt;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.smelter.ModSmelter;
import de.wirezat.realisticores.smelter.SmelterBlockEntity;
import de.wirezat.realisticores.smelter.SmelterMenu;
import de.wirezat.realisticores.smelter.SmelterRecipe;
import de.wirezat.realisticores.smelter.Station;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

/** JEI category showing the recipes of one smelter. */
public class SmelterCategory implements IRecipeCategory<SmelterRecipe> {
    private static final Map<Station, RecipeType<SmelterRecipe>> TYPES = Arrays.stream(Station.values())
            .collect(Collectors.toMap(Function.identity(), station -> RecipeType.create(RealisticOres.MOD_ID,
                    station.getSerializedName(), SmelterRecipe.class)));

    private final Station station;
    private final MachineCard card;
    private final IDrawable icon;

    /**
     * Creates the category.
     *
     * @param helper JEI drawing helper
     * @param station furnace whose recipes the category shows
     */
    public SmelterCategory(IGuiHelper helper, Station station) {
        this.station = station;
        this.card = new MachineCard(helper, station.getSerializedName(), true);
        this.icon = helper.createDrawableItemLike(ModSmelter.block(station));
    }

    /**
     * Gives the JEI recipe type of a furnace.
     *
     * @param station the furnace
     * @return its recipe type
     */
    public static RecipeType<SmelterRecipe> type(Station station) {
        return TYPES.get(station);
    }

    @Override
    public RecipeType<SmelterRecipe> getRecipeType() {
        return type(station);
    }

    @Override
    public Component getTitle() {
        return ModSmelter.block(station).getName();
    }

    @Override
    public int getWidth() {
        return MachineCard.WIDTH;
    }

    @Override
    public int getHeight() {
        return card.height();
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, SmelterRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, SmelterMenu.INPUT_X - MachineCard.ORIGIN_X,
                SmelterMenu.PRIMARY_Y - MachineCard.ORIGIN_Y)
                .addItemStacks(List.of(recipe.primary().getItems()));
        recipe.secondary().ifPresent(secondary -> builder
                .addSlot(RecipeIngredientRole.INPUT, SmelterMenu.INPUT_X - MachineCard.ORIGIN_X,
                        SmelterMenu.SECONDARY_Y - MachineCard.ORIGIN_Y)
                .addItemStacks(List.of(secondary.getItems())));
        recipe.primaryMolten().ifPresent(liquid -> {
            IRecipeSlotBuilder slot = liquid(builder, RecipeIngredientRole.INPUT, SmelterMenu.MOLTEN_INPUT_X,
                    SmelterMenu.PRIMARY_Y);
            Arrays.stream(liquid.getFluids()).forEach(stack -> slot.addFluidStack(stack.getFluid(), liquid.amount()));
        });
        if (station == Station.PHLEGETHON_FORGE) {
            builder.addSlot(RecipeIngredientRole.RENDER_ONLY, SmelterMenu.INPUT_X - MachineCard.ORIGIN_X,
                    SmelterMenu.FUEL_Y - MachineCard.ORIGIN_Y)
                    .addIngredients(Ingredient.of(SmelterBlockEntity.PHLEGETHON_FUEL));
        }
        if (recipe.star().needed()) {
            builder.addSlot(RecipeIngredientRole.CATALYST, SmelterMenu.STAR_X - MachineCard.ORIGIN_X,
                    SmelterMenu.STAR_Y - MachineCard.ORIGIN_Y)
                    .addItemStack(new ItemStack(Items.NETHER_STAR));
        }
        if (!recipe.onlyMelts()) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, SmelterMenu.OUTPUT_X - MachineCard.ORIGIN_X,
                    SmelterMenu.RESULT_Y - MachineCard.ORIGIN_Y)
                    .addItemStack(recipe.result()).addRichTooltipCallback((slot, tooltip) -> recipe.star().count()
                            .ifPresent(count -> tooltip.add(Component.translatable(
                                    "gui.realisticores.smelter.nether_star_count", count))));
        }
        if (!recipe.byproduct().isEmpty()) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, SmelterMenu.OUTPUT_X - MachineCard.ORIGIN_X,
                    SmelterMenu.BYPRODUCT_Y - MachineCard.ORIGIN_Y)
                    .addItemStack(recipe.byproduct());
        }
        molten(builder, recipe.result(), SmelterMenu.RESULT_Y);
        molten(builder, recipe.byproduct(), SmelterMenu.BYPRODUCT_Y);
    }

    /**
     * Adds what a product is before it cools down.
     *
     * @param builder layout of the recipe
     * @param product the solid product, may be empty
     * @param y row in the window
     */
    private static void molten(IRecipeLayoutBuilder builder, ItemStack product, int y) {
        Melt.of(product).ifPresent(melt -> liquid(builder, RecipeIngredientRole.OUTPUT, SmelterMenu.MOLTEN_OUTPUT_X, y)
                .addFluidStack(melt.metal().source().get(), melt.amount()));
    }

    /**
     * Adds an empty place for molten metal.
     *
     * @param builder layout of the recipe
     * @param role whether the metal goes in or comes out
     * @param x column in the window
     * @param y row in the window
     * @return the place
     */
    private static IRecipeSlotBuilder liquid(IRecipeLayoutBuilder builder, RecipeIngredientRole role, int x, int y) {
        return builder.addSlot(role, x - MachineCard.ORIGIN_X, y - MachineCard.ORIGIN_Y)
                .setFluidRenderer(SmelterBlockEntity.MOLTEN_CAPACITY, false, 16, 16);
    }

    @Override
    public void draw(SmelterRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
            double mouseY) {
        List<Item> inputs = slots.getSlotViews(RecipeIngredientRole.INPUT).stream()
                .map(slot -> slot.getDisplayedItemStack().orElse(ItemStack.EMPTY).getItem()).toList();
        card.draw(graphics, new MachineRun(MachineRun.State.RUNNING, 0, 0, recipe.result().getItem(),
                recipe.byproduct().getItem(), Items.AIR, 0)
                .withInputs(inputs.getFirst(), inputs.size() > 1 ? inputs.get(1) : Items.AIR)
                .withStar(recipe.star().needed()),
                Component.translatable("gui.realisticores.smelter.time", recipe.time() / 20));
    }
}
