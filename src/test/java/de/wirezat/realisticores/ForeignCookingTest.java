package de.wirezat.realisticores;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;
import net.minecraft.world.item.crafting.StonecutterRecipe;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class ForeignCookingTest {
    private static final TagKey<Item> RAW_TIN = tag("c:raw_materials/tin");
    private static final TagKey<Item> CASSITERITE = tag("c:raw_materials/cassiterite");
    private static final ItemStack RESULT = new ItemStack(Items.IRON_INGOT);

    private static TagKey<Item> tag(String id) {
        return TagKey.create(Registries.ITEM, ResourceLocation.parse(id));
    }

    @BeforeAll
    static void bindTags() {
        var cassiterite = BuiltInRegistries.ITEM.wrapAsHolder(ModItems.CASSITERITE.get());
        var foreign = BuiltInRegistries.ITEM.wrapAsHolder(Items.RAW_IRON);
        BuiltInRegistries.ITEM.bindTags(Map.of(
                RAW_TIN, List.of(cassiterite, foreign),
                CASSITERITE, List.of(cassiterite),
                ForeignCooking.OWN_COOKING_ONLY, List.of(cassiterite)));
    }

    private static Recipe<?> smelting(Ingredient ingredient) {
        return new SmeltingRecipe("", CookingBookCategory.MISC, ingredient, RESULT, 0.7F, 200);
    }

    private static RecipeManager stripped(String id, Recipe<?> recipe) {
        RecipeManager manager = new RecipeManager(RegistryAccess.EMPTY);
        manager.replaceRecipes(List.of(new RecipeHolder<>(ResourceLocation.parse(id), recipe)));
        ForeignCooking.strip(manager);
        return manager;
    }

    private static boolean accepts(RecipeManager manager, Item item) {
        return manager.getRecipes().stream().flatMap(holder -> holder.value().getIngredients().stream())
                .anyMatch(ingredient -> ingredient.test(new ItemStack(item)));
    }

    @Test
    void foreignCookingLosesOnlyOwnItemsOfItsTag() {
        Stream.<Function<Ingredient, Recipe<?>>>of(
                ForeignCookingTest::smelting,
                tin -> new BlastingRecipe("", CookingBookCategory.MISC, tin, RESULT, 0.7F, 100),
                tin -> new SmokingRecipe("", CookingBookCategory.MISC, tin, RESULT, 0.7F, 100),
                tin -> new CampfireCookingRecipe("", CookingBookCategory.MISC, tin, RESULT, 0.7F, 600)
        ).forEach(recipe -> {
            RecipeManager manager = stripped("other:tin", recipe.apply(Ingredient.of(RAW_TIN)));
            assertFalse(accepts(manager, ModItems.CASSITERITE.get()));
            assertTrue(accepts(manager, Items.RAW_IRON));
        });
    }

    @Test
    void ownRecipeStays() {
        assertTrue(accepts(stripped("realisticores:tin", smelting(Ingredient.of(RAW_TIN))),
                ModItems.CASSITERITE.get()));
    }

    @Test
    void otherRecipeTypesStay() {
        assertTrue(accepts(stripped("other:tin", new StonecutterRecipe("", Ingredient.of(RAW_TIN), RESULT)),
                ModItems.CASSITERITE.get()));
    }

    @Test
    void directlyNamedItemStays() {
        assertTrue(accepts(stripped("other:tin", smelting(Ingredient.of(ModItems.CASSITERITE.get()))),
                ModItems.CASSITERITE.get()));
    }

    @Test
    void recipeWithoutRemainingItemsIsRemoved() {
        assertTrue(stripped("other:tin", smelting(Ingredient.of(CASSITERITE))).getRecipes().isEmpty());
    }
}
