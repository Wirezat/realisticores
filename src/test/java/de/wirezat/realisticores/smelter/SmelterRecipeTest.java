package de.wirezat.realisticores.smelter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import org.junit.jupiter.api.Test;

class SmelterRecipeTest {
    private static SmelterRecipe bronze() {
        return new SmelterRecipe(Station.CRUCIBLE, SizedIngredient.of(Items.COPPER_INGOT, 3),
                Optional.of(SizedIngredient.of(Items.LAPIS_LAZULI, 1)), new ItemStack(Items.GOLD_INGOT, 4),
                ItemStack.EMPTY, 800);
    }

    private static SmelterRecipe single() {
        return new SmelterRecipe(Station.CRUCIBLE, SizedIngredient.of(Items.CLAY_BALL, 4), Optional.empty(),
                new ItemStack(Items.BRICK, 4), ItemStack.EMPTY, 800);
    }

    private static SmelterInput input(Station station, Item primary, int count, Item secondary, int secondaryCount) {
        return new SmelterInput(station, new ItemStack(primary, count), new ItemStack(secondary, secondaryCount));
    }

    @Test
    void recipeNeedsItsStationAndFullCounts() {
        SmelterRecipe bronze = bronze();
        assertTrue(bronze.matches(input(Station.CRUCIBLE, Items.COPPER_INGOT, 3, Items.LAPIS_LAZULI, 1), null));
        assertFalse(bronze.matches(input(Station.CRUCIBLE, Items.COPPER_INGOT, 2, Items.LAPIS_LAZULI, 1), null));
        assertFalse(bronze.matches(input(Station.CRUCIBLE, Items.COPPER_INGOT, 3, Items.AIR, 0), null));
        assertFalse(bronze.matches(input(Station.SHAFT_FURNACE, Items.COPPER_INGOT, 3, Items.LAPIS_LAZULI, 1), null));
    }

    @Test
    void leftoverInSecondSlotDoesNotBlockSingleInputRecipe() {
        assertTrue(single().matches(input(Station.CRUCIBLE, Items.CLAY_BALL, 4, Items.COAL, 5), null));
    }

    @Test
    void ingredientsListBothInputs() {
        assertEquals(2, bronze().getIngredients().size());
        assertEquals(1, single().getIngredients().size());
    }
}
