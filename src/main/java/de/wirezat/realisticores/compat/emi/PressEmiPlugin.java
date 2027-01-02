package de.wirezat.realisticores.compat.emi;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.casting.MoldRecipe;
import de.wirezat.realisticores.forge.Forging;
import de.wirezat.realisticores.press.ModPress;
import de.wirezat.realisticores.press.PressRecipe;
import de.wirezat.realisticores.smelter.ModSmelter;
import de.wirezat.realisticores.smelter.Recycling;
import de.wirezat.realisticores.smelter.SmelterRecipe;
import de.wirezat.realisticores.smelter.Station;
import dev.emi.emi.api.EmiEntrypoint;
import dev.emi.emi.api.EmiPlugin;
import dev.emi.emi.api.EmiRegistry;
import dev.emi.emi.api.recipe.EmiRecipeCategory;
import dev.emi.emi.api.recipe.EmiWorldInteractionRecipe;
import dev.emi.emi.api.recipe.VanillaEmiRecipeCategories;
import dev.emi.emi.api.stack.EmiStack;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.material.Fluids;

/** EMI plugin of the crystal press, the smelters, the molds and forging. */
@EmiEntrypoint
public class PressEmiPlugin implements EmiPlugin {
    public static final ResourceLocation CATEGORY_ID =
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "crystal_press");

    @Override
    public void register(EmiRegistry registry) {
        EmiStack icon = EmiStack.of(ModBlocks.CRYSTAL_PRESS.get());
        EmiRecipeCategory category = new EmiRecipeCategory(CATEGORY_ID, icon);
        registry.addCategory(category);
        registry.addWorkstation(category, icon);
        for (RecipeHolder<PressRecipe> holder
                : registry.getRecipeManager().getAllRecipesFor(ModPress.PRESS_TYPE.get())) {
            registry.addRecipe(new PressEmiRecipe(category, holder.id(), holder.value()));
        }
        for (Station station : Station.values()) {
            registerSmelter(registry, station);
        }
        registerCasting(registry);
        for (ItemLike anvil : List.of(ModBlocks.BRONZE_ANVIL, ModBlocks.CHIPPED_BRONZE_ANVIL,
                ModBlocks.DAMAGED_BRONZE_ANVIL)) {
            registry.addWorkstation(VanillaEmiRecipeCategories.ANVIL_REPAIRING, EmiStack.of(anvil));
        }
        Forging.all().forEach((input, result) -> registry.addRecipe(new ForgingEmiRecipe(
                BuiltInRegistries.ITEM.getKey(input).withPrefix("/forging/"), input, result)));
        registry.addRecipe(EmiWorldInteractionRecipe.builder()
                .id(ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "/slag_quenching"))
                .leftInput(EmiStack.of(ModItems.SLAG))
                .rightInput(EmiStack.of(Items.CAULDRON), true)
                .rightInput(EmiStack.of(Fluids.WATER), true)
                .output(EmiStack.of(Items.SAND)).build());
    }

    /**
     * Adds the category of the molds with every metal.
     *
     * @param registry the EMI registry
     */
    private static void registerCasting(EmiRegistry registry) {
        EmiStack icon = EmiStack.of(ModBlocks.TUNDISH);
        EmiRecipeCategory category = new EmiRecipeCategory(
                ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "casting"), icon);
        registry.addCategory(category);
        registry.addWorkstation(category, icon);
        ModBlocks.MOLDS.values().forEach(mold -> registry.addWorkstation(category, EmiStack.of(mold)));
        MoldRecipe.all().forEach(recipe -> registry.addRecipe(new CastingEmiRecipe(category, recipe)));
    }

    /**
     * Adds the category of a furnace with its recipes.
     *
     * @param registry the EMI registry
     * @param station the furnace
     */
    private static void registerSmelter(EmiRegistry registry, Station station) {
        EmiStack icon = EmiStack.of(ModSmelter.block(station));
        EmiRecipeCategory category = new EmiRecipeCategory(
                ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, station.getSerializedName()), icon);
        registry.addCategory(category);
        registry.addWorkstation(category, icon);
        for (RecipeHolder<SmelterRecipe> holder
                : registry.getRecipeManager().getAllRecipesFor(ModSmelter.SMELTER_TYPE.get())) {
            if (holder.value().station() == station) {
                List<SmelterRecipe> variants = holder.value().variants();
                registry.addRecipe(new SmelterEmiRecipe(category, holder.id(), variants.getFirst()));
                variants.stream().skip(1).forEach(molten -> registry.addRecipe(new SmelterEmiRecipe(category,
                        holder.id().withPath(path -> "/" + path + "_molten"), molten)));
            }
        }
        Recycling.of(station, registry.getRecipeManager()).all().forEach((name, recipe) -> registry.addRecipe(
                new SmelterEmiRecipe(category, category.getId().withPath(path -> "/" + path + "/" + name), recipe)));
    }
}
