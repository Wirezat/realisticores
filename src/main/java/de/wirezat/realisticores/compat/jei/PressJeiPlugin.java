package de.wirezat.realisticores.compat.jei;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.client.SmelterScreen;
import de.wirezat.realisticores.forge.Forging;
import de.wirezat.realisticores.kimberlite.KimberlitePipe;
import de.wirezat.realisticores.porphyry.PorphyryCopper;
import de.wirezat.realisticores.press.ModPress;
import de.wirezat.realisticores.smelter.ModSmelter;
import de.wirezat.realisticores.smelter.SmelterRecipe;
import de.wirezat.realisticores.smelter.Station;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.RecipeTypes;
import mezz.jei.api.gui.handlers.IGuiClickableArea;
import mezz.jei.api.gui.handlers.IGuiContainerHandler;
import mezz.jei.api.helpers.IGuiHelper;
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
import net.minecraft.world.item.crafting.RecipeHolder;
import net.neoforged.neoforge.registries.DeferredItem;

/** JEI plugin: recipes of the press, the smelters and forging, deposits, their trails and info pages. */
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
                new DepositCategory(helper), new SmelterCategory(helper, Station.CRUCIBLE),
                new SmelterCategory(helper, Station.SHAFT_FURNACE));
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
                    smelting.stream().filter(recipe -> recipe.station() == station).toList());
        }
        registration.addRecipes(RecipeTypes.ANVIL, Forging.all().entrySet().stream()
                .map(entry -> registration.getVanillaRecipeFactory().createAnvilRecipe(new ItemStack(entry.getKey()),
                        List.of(), List.of(new ItemStack(entry.getValue())), BuiltInRegistries.ITEM
                                .getKey(entry.getKey()).withPrefix("forging/")))
                .toList());
        Map<String, Item> maps = Map.of(KimberlitePipe.ID, ModItems.KIMBERLITE_MAP.get(),
                PorphyryCopper.ID, ModItems.PORPHYRY_MAP.get());
        registration.addRecipes(ProspectingCategory.TYPE, OreConfig.registry().deposits().values().stream()
                .filter(deposit -> !deposit.indicators().isEmpty())
                .map(deposit -> new ProspectingCategory.Recipe(deposit,
                        Optional.ofNullable(maps.get(deposit.id())).stream().toList()))
                .toList());
        registration.addRecipes(DepositCategory.TYPE, DepositCategory.Recipe.all(OreConfig.resolved()));
        registration.addItemStackInfo(ModItems.PANS.stream().map(DeferredItem::toStack).toList(),
                Component.translatable("jei.realisticores.pan"));
        registration.addIngredientInfo(ModItems.KIMBERLITE_MAP.get(),
                Component.translatable("jei.realisticores.kimberlite_map"));
        registration.addIngredientInfo(ModItems.PORPHYRY_MAP.get(),
                Component.translatable("jei.realisticores.porphyry_map"));
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.CRYSTAL_PRESS.get()), PressCategory.TYPE);
        ModItems.PANS.forEach(pan -> registration.addRecipeCatalyst(pan, ProspectingCategory.TYPE));
        for (Station station : Station.values()) {
            registration.addRecipeCatalyst(new ItemStack(ModSmelter.block(station)), SmelterCategory.type(station));
        }
        registration.addRecipeCatalyst(new ItemStack(ModBlocks.BRONZE_ANVIL.get()), RecipeTypes.ANVIL);
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        JerOres.hide(runtime);
    }

    @Override
    public void registerGuiHandlers(IGuiHandlerRegistration registration) {
        registration.addGuiContainerHandler(SmelterScreen.class, new IGuiContainerHandler<>() {
            @Override
            public Collection<IGuiClickableArea> getGuiClickableAreas(SmelterScreen screen, double x, double y) {
                return List.of(IGuiClickableArea.createBasic(114, 21, 22, 15,
                        SmelterCategory.type(screen.getMenu().station())));
            }
        });
    }
}
