package de.wirezat.realisticores.compat.jei;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.Deposits;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** JEI category showing, per deposit, its ores, a cut-away picture and how and where it formed. */
public class DepositCategory implements IRecipeCategory<DepositCategory.Recipe> {
    public static final RecipeType<Recipe> TYPE = RecipeType.create(RealisticOres.MOD_ID, "deposit", Recipe.class);
    static final String KEY = "jei.realisticores.deposit";
    private static final int WIDTH = 180;
    private static final int HEIGHT = 216;
    private static final int SLOTS_Y = 12;
    private static final int SLOT_SIZE = 18;
    private static final int SLOTS_PER_ROW = 10;
    private static final int PICTURE_WIDTH = 160;
    private static final int PICTURE_HEIGHT = 80;
    private static final int PICTURE_GAP = 3;
    private static final int TEXT_GAP = 4;

    private final IDrawable icon;
    private final Map<String, IDrawable> pictures;

    /**
     * One deposit with everything mined from it.
     *
     * @param deposit deposit id
     * @param ores for each ore the blocks it occurs as and the items found with it
     * @param rocks rocks and soils of the deposit and what they drop
     */
    public record Recipe(String deposit, List<List<ItemStack>> ores, List<ItemStack> rocks) {
        /**
         * Lists the pages of all deposits that generate.
         *
         * @param resolved the config values resolved against the ore data
         * @return one page per active deposit with its rocks and enabled ores
         */
        static List<Recipe> all(OreConfig.Resolved resolved) {
            return Deposits.ALL.stream().map(DepositType::id).filter(resolved::active)
                    .map(id -> new Recipe(id, resolved.minerals(id).stream().filter(ActiveMineral::enabled)
                            .map(Recipe::finds).filter(finds -> !finds.isEmpty()).toList(),
                            stacks(withDrops(OreConfig.registry().deposits().get(id).rocks()))))
                    .toList();
        }

        /**
         * Lists the blocks an ore occurs as and the items found with it.
         *
         * @param mineral an enabled ore of a deposit
         * @return its blocks in all zones, then its finds, each once
         */
        private static List<ItemStack> finds(ActiveMineral mineral) {
            List<String> blocks = mineral.zones().stream().map(mineral::blockFor).toList();
            List<String> finds = OreConfig.registry().ores().get(mineral.ore()).finds();
            return stacks(finds.isEmpty() ? withDrops(blocks) : Stream.concat(blocks.stream(), finds.stream()));
        }

        /**
         * Adds to blocks what they drop.
         *
         * @param blocks block ids
         * @return the block ids, then the ids of the items they drop
         */
        private static Stream<String> withDrops(List<String> blocks) {
            return Stream.concat(blocks.stream(), blocks.stream().flatMap(block -> BlockDrops.of(block).stream()));
        }

        /**
         * Turns ids into stacks.
         *
         * @param ids block or item ids
         * @return one stack per id, each once, without ids that have no item
         */
        private static List<ItemStack> stacks(Stream<String> ids) {
            return ids.distinct().map(ResourceLocation::tryParse).filter(Objects::nonNull)
                    .map(BuiltInRegistries.ITEM::get).map(ItemStack::new).filter(stack -> !stack.isEmpty()).toList();
        }

        /**
         * Gives where the picture starts, right below the last row of ore slots.
         *
         * @return Y position in pixels
         */
        int pictureY() {
            return SLOTS_Y + Math.ceilDiv(ores.size(), SLOTS_PER_ROW) * SLOT_SIZE + PICTURE_GAP;
        }
    }

    /**
     * Creates the category.
     *
     * @param helper JEI drawing helper
     */
    public DepositCategory(IGuiHelper helper) {
        this.icon = helper.createDrawableItemLike(ModBlocks.POTASSIC_CHALCOPYRITE_ORE.get());
        this.pictures = Deposits.ALL.stream().map(DepositType::id).collect(Collectors.toMap(id -> id,
                id -> helper.drawableBuilder(ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID,
                        "textures/gui/deposit/" + id + ".png"), 0, 0, PICTURE_WIDTH, PICTURE_HEIGHT)
                        .setTextureSize(PICTURE_WIDTH, PICTURE_HEIGHT).build()));
    }

    @Override
    public RecipeType<Recipe> getRecipeType() {
        return TYPE;
    }

    @Override
    public Component getTitle() {
        return Component.translatable(KEY);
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
    public void setRecipe(IRecipeLayoutBuilder builder, Recipe recipe, IFocusGroup focuses) {
        for (int i = 0; i < recipe.ores().size(); i++) {
            builder.addSlot(RecipeIngredientRole.OUTPUT, 1 + i % SLOTS_PER_ROW * SLOT_SIZE,
                    SLOTS_Y + 1 + i / SLOTS_PER_ROW * SLOT_SIZE).setStandardSlotBackground()
                    .addItemStacks(recipe.ores().get(i));
        }
        builder.addInvisibleIngredients(RecipeIngredientRole.OUTPUT).addItemStacks(recipe.rocks());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, Recipe recipe, IFocusGroup focuses) {
        String key = KEY + "." + recipe.deposit();
        int textY = recipe.pictureY() + PICTURE_HEIGHT + TEXT_GAP;
        builder.addText(Component.translatable(key + ".name"), WIDTH, 10).setColor(ProspectingCategory.TEXT_COLOR);
        builder.addText(Component.translatable(key + ".text"), WIDTH, HEIGHT - textY).setPosition(0, textY)
                .setLineSpacing(1).setColor(ProspectingCategory.TEXT_COLOR);
    }

    @Override
    public void draw(Recipe recipe, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        pictures.get(recipe.deposit()).draw(graphics, (WIDTH - PICTURE_WIDTH) / 2, recipe.pictureY());
    }
}
