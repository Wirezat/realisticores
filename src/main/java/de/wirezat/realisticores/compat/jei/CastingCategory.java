package de.wirezat.realisticores.compat.jei;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.casting.Basin;
import de.wirezat.realisticores.casting.Mold;
import de.wirezat.realisticores.casting.MoldRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.neoforge.NeoForgeTypes;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;

/** JEI category showing what the molds make of each molten metal. */
public class CastingCategory implements IRecipeCategory<MoldRecipe> {
    public static final RecipeType<MoldRecipe> TYPE =
            RecipeType.create(RealisticOres.MOD_ID, "casting", MoldRecipe.class);
    private static final int WIDTH = 126;
    private static final int HEIGHT = 32;
    private static final int TEXT_COLOR = 0xFF404040;

    private final IDrawable icon;

    /**
     * Creates the category.
     *
     * @param helper JEI drawing helper
     */
    public CastingCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemLike(ModBlocks.TUNDISH);
    }

    @Override
    public RecipeType<MoldRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("emi.category.realisticores.casting");
    }

    @Override
    public int getWidth() {
        return WIDTH;
    }

    @Override
    public int getHeight() {
        return HEIGHT;
    }

    @Override
    public IDrawable getIcon() {
        return icon;
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, MoldRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 1, 1).setStandardSlotBackground()
                .setFluidRenderer(Basin.CAPACITY, false, 16, 16)
                .addIngredients(NeoForgeTypes.FLUID_STACK, recipe.metal().liquids().stream()
                        .map(liquid -> new FluidStack(liquid, recipe.mold().amount())).toList());
        if (recipe.mold() == Mold.BUCKET) {
            builder.addSlot(RecipeIngredientRole.INPUT, 21, 1).setStandardSlotBackground().addItemLike(Items.BUCKET);
        }
        builder.addSlot(RecipeIngredientRole.CATALYST, 45, 1).setStandardSlotBackground()
                .addItemLike(ModBlocks.MOLDS.get(recipe.mold()));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 105, 1).setOutputSlotBackground()
                .addItemStack(recipe.result());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, MoldRecipe recipe, IFocusGroup focuses) {
        builder.addAnimatedRecipeArrowWidget(recipe.time(false)).setPosition(70, 1);
        builder.addText(recipe.timeText(Minecraft.getInstance().getLanguageManager().getJavaLocale()), WIDTH,
                10).setPosition(0, 22).setColor(TEXT_COLOR);
    }
}
