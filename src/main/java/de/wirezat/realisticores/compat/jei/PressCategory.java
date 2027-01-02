package de.wirezat.realisticores.compat.jei;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.press.PressRecipe;
import de.wirezat.realisticores.press.PressSeed;
import java.util.Arrays;
import java.util.List;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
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

/** JEI category showing the crystal press recipes. */
public class PressCategory implements IRecipeCategory<PressRecipe> {
    public static final RecipeType<PressRecipe> TYPE =
            RecipeType.create(RealisticOres.MOD_ID, "crystal_press", PressRecipe.class);

    private final MachineCard card;
    private final IDrawable icon;

    /**
     * Creates the category.
     *
     * @param helper JEI drawing helper
     */
    public PressCategory(IGuiHelper helper) {
        this.card = new MachineCard(helper, "crystal_press", false);
        this.icon = helper.createDrawableItemLike(ModBlocks.CRYSTAL_PRESS.get());
    }

    @Override
    public RecipeType<PressRecipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable("block.realisticores.crystal_press");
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
    public void setRecipe(IRecipeLayoutBuilder builder, PressRecipe recipe, IFocusGroup focuses) {
        List<ItemStack> materials = Arrays.stream(recipe.material().getItems())
                .map(stack -> stack.copyWithCount(recipe.materialCount())).toList();
        builder.addSlot(RecipeIngredientRole.INPUT, 36 - MachineCard.ORIGIN_X, 20 - MachineCard.ORIGIN_Y)
                .addItemStacks(materials);
        builder.addSlot(RecipeIngredientRole.INPUT, 10 - MachineCard.ORIGIN_X, 20 - MachineCard.ORIGIN_Y)
                .addItemStacks(Arrays.asList(recipe.catalyst().getItems()));
        builder.addSlot(RecipeIngredientRole.CATALYST, 36 - MachineCard.ORIGIN_X, 58 - MachineCard.ORIGIN_Y)
                .addItemStack(new ItemStack(Items.COAL));
        builder.addSlot(RecipeIngredientRole.CATALYST, 10 - MachineCard.ORIGIN_X, 58 - MachineCard.ORIGIN_Y)
                .addItemStacks(PressSeed.all());
        builder.addSlot(RecipeIngredientRole.OUTPUT, 150 - MachineCard.ORIGIN_X, 58 - MachineCard.ORIGIN_Y)
                .addItemStack(recipe.result());
    }

    /**
     * Gives the first item an ingredient takes.
     *
     * @param ingredient the ingredient
     * @return the item, air without one
     */
    private static Item first(Ingredient ingredient) {
        return Arrays.stream(ingredient.getItems()).findFirst().orElse(ItemStack.EMPTY).getItem();
    }

    @Override
    public void draw(PressRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        Item material = first(recipe.material());
        Item catalyst = first(recipe.catalyst());
        card.draw(graphics, new MachineRun(MachineRun.State.RUNNING, 0, 0, catalyst, Items.AIR, Items.AIR,
                recipe.result().getCount()).withInputs(material, Items.AIR),
                Component.translatable("gui.realisticores.crystal_press.time", recipe.time() / 20));
    }
}
