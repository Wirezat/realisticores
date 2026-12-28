package de.wirezat.realisticores.compat.jei;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.smelter.ModSmelter;
import de.wirezat.realisticores.smelter.SmelterRecipe;
import de.wirezat.realisticores.smelter.Station;
import java.util.List;
import java.util.stream.IntStream;
import mezz.jei.api.gui.ITickTimer;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.drawable.IDrawableAnimated;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** JEI category showing the recipes of the crucible or the shaft furnace. */
public class SmelterCategory implements IRecipeCategory<SmelterRecipe> {
    private static final RecipeType<SmelterRecipe> CRUCIBLE =
            RecipeType.create(RealisticOres.MOD_ID, "crucible", SmelterRecipe.class);
    private static final RecipeType<SmelterRecipe> SHAFT_FURNACE =
            RecipeType.create(RealisticOres.MOD_ID, "shaft_furnace", SmelterRecipe.class);
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "textures/gui/container/smelter.png");
    private static final int ORIGIN_X = 12;
    private static final int ORIGIN_Y = 13;
    private static final int WIDTH = 154;
    private static final int HEIGHT = 63;
    private static final int POT_STAGES = 8;
    private static final int CYCLE = 200;

    private final Station station;
    private final IDrawable background;
    private final IDrawable icon;
    private final IDrawable flame;
    private final IDrawable arrow;
    private final IDrawable embers;
    private final List<IDrawable> pot;
    private final ITickTimer potStage;

    /**
     * Creates the category.
     *
     * @param helper JEI drawing helper
     * @param station furnace whose recipes the category shows
     */
    public SmelterCategory(IGuiHelper helper, Station station) {
        this.station = station;
        this.background = helper.createDrawable(TEXTURE, ORIGIN_X, ORIGIN_Y, WIDTH, HEIGHT);
        this.icon = helper.createDrawableItemLike(ModSmelter.block(station));
        this.flame = helper.createAnimatedDrawable(helper.createDrawable(TEXTURE, 176, 0, 14, 14), 300,
                IDrawableAnimated.StartDirection.TOP, true);
        this.arrow = helper.createAnimatedDrawable(helper.createDrawable(TEXTURE, 176, 14, 22, 15), CYCLE,
                IDrawableAnimated.StartDirection.LEFT, false);
        this.embers = helper.createDrawable(TEXTURE, 176, 29, 30, 8);
        this.pot = IntStream.range(0, POT_STAGES)
                .<IDrawable>mapToObj(stage -> helper.createDrawable(TEXTURE, stage * 30, 168, 30, 32)).toList();
        this.potStage = helper.createTickTimer(CYCLE, POT_STAGES - 1, false);
    }

    /**
     * Gives the JEI recipe type of a furnace.
     *
     * @param station the furnace
     * @return its recipe type
     */
    public static RecipeType<SmelterRecipe> type(Station station) {
        return station == Station.CRUCIBLE ? CRUCIBLE : SHAFT_FURNACE;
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
    public void setRecipe(IRecipeLayoutBuilder builder, SmelterRecipe recipe, IFocusGroup focuses) {
        builder.addSlot(RecipeIngredientRole.INPUT, 17 - ORIGIN_X, 18 - ORIGIN_Y)
                .addItemStacks(List.of(recipe.primary().getItems()));
        recipe.secondary().ifPresent(secondary -> builder
                .addSlot(RecipeIngredientRole.INPUT, 43 - ORIGIN_X, 18 - ORIGIN_Y)
                .addItemStacks(List.of(secondary.getItems())));
        builder.addSlot(RecipeIngredientRole.OUTPUT, 144 - ORIGIN_X, 20 - ORIGIN_Y).addItemStack(recipe.result());
        if (!recipe.byproduct().isEmpty()) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, 144 - ORIGIN_X, 54 - ORIGIN_Y)
                    .addItemStack(recipe.byproduct());
        }
    }

    @Override
    public void draw(SmelterRecipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX,
            double mouseY) {
        background.draw(graphics);
        flame.draw(graphics, 44 - ORIGIN_X, 36 - ORIGIN_Y);
        embers.draw(graphics, 77 - ORIGIN_X, 60 - ORIGIN_Y);
        pot.get(potStage.getValue()).draw(graphics, 77 - ORIGIN_X, 31 - ORIGIN_Y);
        arrow.draw(graphics, 114 - ORIGIN_X, 21 - ORIGIN_Y);
        Component time = Component.translatable("gui.realisticores.smelter.time", recipe.time() / 20);
        graphics.drawString(Minecraft.getInstance().font, time, 114 - ORIGIN_X, 40 - ORIGIN_Y, 0xFF404040, false);
    }
}
