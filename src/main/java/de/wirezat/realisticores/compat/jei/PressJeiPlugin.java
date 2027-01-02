package de.wirezat.realisticores.compat.jei;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.casting.MoldRecipe;
import de.wirezat.realisticores.client.CrystalPressScreen;
import de.wirezat.realisticores.client.SmelterScreen;
import de.wirezat.realisticores.client.book.RecipeLookup;
import de.wirezat.realisticores.client.machine.MachineLayout;
import de.wirezat.realisticores.client.machine.MachineWindow;
import de.wirezat.realisticores.forge.Forging;
import de.wirezat.realisticores.press.ModPress;
import de.wirezat.realisticores.smelter.ModSmelter;
import de.wirezat.realisticores.smelter.Recycling;
import de.wirezat.realisticores.smelter.SmelterRecipe;
import de.wirezat.realisticores.smelter.Station;
import de.wirezat.realisticores.survey.SurveyMaps;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IGuiHandlerRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.registries.DeferredItem;

/** JEI plugin: recipes of the press, the smelters, the molds and forging, deposits, their trails and info pages. */
@JeiPlugin
public class PressJeiPlugin implements IModPlugin {
    @Override
    public ResourceLocation getPluginUid() {
        return ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        IGuiHelper helper = registration.getJeiHelpers().getGuiHelper();
        registration.addRecipeCategories(new PressCategory(helper), new ProspectingCategory(helper),
                new DepositCategory(helper), new CastingCategory(helper));
        for (Station station : Station.values()) {
            registration.addRecipeCategories(new SmelterCategory(helper, station));
        }
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        registration.addRecipes(PressCategory.TYPE,
                Minecraft.getInstance().level.getRecipeManager().getAllRecipesFor(ModPress.PRESS_TYPE.get()).stream()
                        .map(RecipeHolder::value).toList());
        List<SmelterRecipe> smelting = Minecraft.getInstance().level.getRecipeManager()
                .getAllRecipesFor(ModSmelter.SMELTER_TYPE.get()).stream().map(RecipeHolder::value).toList();
        for (Station station : Station.values()) {
            registration.addRecipes(SmelterCategory.type(station),
                    smelting.stream().filter(recipe -> recipe.station() == station)
                            .flatMap(recipe -> recipe.variants().stream()).toList());
            registration.addRecipes(SmelterCategory.type(station), List.copyOf(Recycling.of(station,
                    Minecraft.getInstance().level.getRecipeManager()).all().values()));
        }
        registration.addRecipes(CastingCategory.TYPE, MoldRecipe.all());
        registration.addRecipes(RecipeTypes.ANVIL, Forging.all().entrySet().stream()
                .map(entry -> registration.getVanillaRecipeFactory().createAnvilRecipe(new ItemStack(entry.getKey()),
                        List.of(), List.of(new ItemStack(entry.getValue())), BuiltInRegistries.ITEM
                                .getKey(entry.getKey()).withPrefix("forging/")))
                .toList());
        Map<String, Item> maps = SurveyMaps.ALL.stream()
                .collect(Collectors.toMap(SurveyMaps.Entry::depositId, map -> map.item().get()));
        registration.addRecipes(ProspectingCategory.TYPE, OreConfig.registry().deposits().values().stream()
                .filter(deposit -> !deposit.indicators().isEmpty())
                .map(deposit -> new ProspectingCategory.Recipe(deposit,
                        Optional.ofNullable(maps.get(deposit.id())).stream().toList()))
                .toList());
        registration.addRecipes(DepositCategory.TYPE, DepositCategory.Recipe.all(OreConfig.resolved()));
        registration.addItemStackInfo(ModItems.PANS.stream().map(DeferredItem::toStack).toList(),
                Component.translatable("jei.realisticores.pan"));
        registration.addItemStackInfo(List.of(ModItems.SLAG.toStack(), new ItemStack(Items.SAND)),
                Component.translatable("jei.realisticores.slag"));
        SurveyMaps.ALL.forEach(map -> registration.addIngredientInfo(map.item().get(),
                Component.translatable("jei.realisticores." + map.item().getId().getPath())));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CRYSTAL_PRESS.get()), PressCategory.TYPE);
        ModItems.PANS.forEach(pan -> registration.addRecipeCatalyst(pan, ProspectingCategory.TYPE));
        for (Station station : Station.values()) {
            registration.addRecipeCatalyst(new ItemStack(ModSmelter.block(station)), SmelterCategory.type(station));
        }
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.TUNDISH), CastingCategory.TYPE);
        ModBlocks.MOLDS.values().forEach(mold ->
                registration.addRecipeCatalyst(new ItemStack(mold), CastingCategory.TYPE));
        for (ItemLike anvil : List.of(ModBlocks.BRONZE_ANVIL, ModBlocks.CHIPPED_BRONZE_ANVIL,
                ModBlocks.DAMAGED_BRONZE_ANVIL)) {
            registration.addRecipeCatalyst(new ItemStack(anvil), RecipeTypes.ANVIL);
        }
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        JerOres.hide(runtime);
        RecipeLookup.use(stack -> runtime.getGuiRuntime().getRecipesGui().show(runtime.getJeiHelpers()
                .getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, stack)));
    }

    @Override
    public void onRuntimeUnavailable() {
        RecipeLookup.use(null);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        addPictureArea(registration, SmelterScreen.class,
                screen -> SmelterCategory.type(screen.getMenu().station()));
        addPictureArea(registration, CrystalPressScreen.class, screen -> PressCategory.TYPE);
    }

    /**
     * Makes the picture in a machine window open the recipes of the machine.
     *
     * @param <T> window of the machine
     * @param registration JEI registration of window handlers
     * @param window class of the window
     * @param type gives the recipe type a window belongs to
     */
    private static <T extends MachineWindow<?>> void addPictureArea(IGuiHandlerRegistration registration,
            Class<T> window, Function<T, RecipeType<?>> type) {
        registration.addGuiContainerHandler(window, new IGuiContainerHandler<T>() {
            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(T screen, double x, double y) {
                return List.of(IGuiClickableArea.createBasic(screen.layout().pictureX(), screen.layout().pictureY(),
                        MachineLayout.PICTURE_SIZE, MachineLayout.PICTURE_SIZE, type.apply(screen)));
            }
        });
    }
}
