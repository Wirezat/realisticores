package de.wirezat.realisticores.client.book;

import java.util.function.Consumer;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Opens the recipes of an item in a recipe viewer, if one is loaded. */
public final class RecipeLookup {
    private static @Nullable Consumer<ItemStack> viewer;

    private RecipeLookup() {
    }

    /**
     * Sets the recipe viewer.
     *
     * @param viewer opens the recipes of an item, null without a viewer
     */
    public static void use(@Nullable Consumer<ItemStack> viewer) {
        RecipeLookup.viewer = viewer;
    }

    /**
     * Tells whether a recipe viewer is loaded.
     *
     * @return true if {@link #show} opens recipes
     */
    static boolean available() {
        return viewer != null;
    }

    /**
     * Opens the recipes of an item; does nothing without a viewer.
     *
     * @param stack the item
     */
    static void show(ItemStack stack) {
        if (viewer != null) {
            viewer.accept(stack);
        }
    }
}
