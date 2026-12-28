package de.wirezat.realisticores;

import de.wirezat.realisticores.mixin.AbstractCookingRecipeAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.ReloadableServerResources;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.common.crafting.DifferenceIngredient;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import org.jetbrains.annotations.Nullable;

/** Keeps ores and raw materials of the mod out of the cooking recipes of other mods. */
public final class ForeignCooking {
    public static final TagKey<Item> OWN_COOKING_ONLY = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "own_cooking_only"));

    private static final Set<RecipeType<?>> COOKING = Set.of(RecipeType.SMELTING, RecipeType.BLASTING,
            RecipeType.SMOKING, RecipeType.CAMPFIRE_COOKING);
    private static final Predicate<ItemStack> OWN = stack -> stack.is(OWN_COOKING_ONLY);

    @Nullable
    private static volatile ReloadableServerResources loading;

    private ForeignCooking() {
    }

    /**
     * Remembers the resources that are being loaded until their tags are bound.
     *
     * @param event start of a server data load
     */
    static void onReload(AddReloadListenerEvent event) {
        loading = event.getServerResources();
    }

    /**
     * Strips the recipes of the finished data load.
     *
     * @param event tag update on the server or the client; only server data loads count
     */
    static void onTagsUpdated(TagsUpdatedEvent event) {
        ReloadableServerResources loaded = loading;
        if (event.getUpdateCause() == TagsUpdatedEvent.UpdateCause.SERVER_DATA_LOAD && loaded != null) {
            loading = null;
            strip(loaded.getRecipeManager());
        }
    }

    /**
     * Takes the items of {@link #OWN_COOKING_ONLY} out of every tag a foreign cooking recipe accepts.
     *
     * @param manager the loaded recipes; recipes left without any item are removed from it
     */
    static void strip(RecipeManager manager) {
        List<RecipeHolder<?>> kept = new ArrayList<>();
        for (RecipeHolder<?> holder : manager.getOrderedRecipes()) {
            if (!holder.id().getNamespace().equals(RealisticOres.MOD_ID) && COOKING.contains(holder.value().getType())
                    && holder.value() instanceof AbstractCookingRecipeAccessor recipe) {
                Ingredient ingredient = recipe.realisticores$getIngredient();
                Ingredient remaining = withoutOwn(ingredient);
                if (remaining != ingredient) {
                    if (remaining.hasNoItems()) {
                        continue;
                    }
                    recipe.realisticores$setIngredient(remaining);
                }
            }
            kept.add(holder);
        }
        if (kept.size() < manager.getOrderedRecipes().size()) {
            manager.replaceRecipes(kept);
        }
    }

    /**
     * Takes the own items out of the tags of an ingredient; items the ingredient names directly stay.
     *
     * @param ingredient ingredient of a foreign recipe
     * @return the ingredient without own items, or the same object if its tags hold none
     */
    private static Ingredient withoutOwn(Ingredient ingredient) {
        if (ingredient.isCustom()) {
            return ingredient.getCustomIngredient().getItems().noneMatch(OWN) ? ingredient
                    : DifferenceIngredient.of(ingredient, Ingredient.of(OWN_COOKING_ONLY));
        }
        boolean changed = false;
        List<Ingredient.Value> values = new ArrayList<>();
        for (Ingredient.Value value : ingredient.getValues()) {
            if (value instanceof Ingredient.TagValue && value.getItems().stream().anyMatch(OWN)) {
                value.getItems().stream().filter(OWN.negate()).map(Ingredient.ItemValue::new).forEach(values::add);
                changed = true;
            } else {
                values.add(value);
            }
        }
        return changed ? Ingredient.fromValues(values.stream()) : ingredient;
    }
}
