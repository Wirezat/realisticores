package de.wirezat.realisticores.smelter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.mojang.serialization.JsonOps;
import java.util.Optional;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import org.junit.jupiter.api.Test;

class SmelterRecipeTest {
    private static SmelterRecipe bronze() {
        return new SmelterRecipe(Station.CRUCIBLE, SizedIngredient.of(Items.COPPER_INGOT, 3),
                Optional.of(SizedIngredient.of(Items.LAPIS_LAZULI, 1)), new ItemStack(Items.GOLD_INGOT, 4),
                ItemStack.EMPTY, 800, StarRule.NONE);
    }

    private static SmelterRecipe single() {
        return new SmelterRecipe(Station.CRUCIBLE, SizedIngredient.of(Items.CLAY_BALL, 4), Optional.empty(),
                new ItemStack(Items.BRICK, 4), ItemStack.EMPTY, 800, StarRule.NONE);
    }

    private static SmelterInput input(Station station, Item primary, int count, Item secondary, int secondaryCount) {
        return new SmelterInput(station, new ItemStack(primary, count), new ItemStack(secondary, secondaryCount),
                FluidStack.EMPTY, false);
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

    private static SmelterRecipe starred(boolean needed, Integer count) {
        return new SmelterRecipe(Station.CRUCIBLE, SizedIngredient.of(Items.RAW_GOLD, 4), Optional.empty(),
                new ItemStack(Items.GOLD_INGOT, 4), ItemStack.EMPTY, 200,
                new StarRule(needed, Optional.ofNullable(count)));
    }

    private static SmelterInput gold(boolean netherStar) {
        return new SmelterInput(Station.CRUCIBLE, new ItemStack(Items.RAW_GOLD, 4), ItemStack.EMPTY, FluidStack.EMPTY,
                netherStar);
    }

    @Test
    void starRecipeWaitsForTheStar() {
        assertFalse(starred(true, null).matches(gold(false), null));
        assertTrue(starred(true, null).matches(gold(true), null));
        assertTrue(starred(false, null).matches(gold(true), null));
    }

    @Test
    void starRaisesTheYieldThatHasToFit() {
        SmelterRecipe recipe = starred(false, 6);
        assertEquals(4, recipe.result(false).getCount());
        assertEquals(6, recipe.result(true).getCount());
        assertEquals(4, starred(true, null).result(true).getCount());
        assertFalse(SmelterOutputs.fits(new ItemStack(Items.GOLD_INGOT, 60), recipe.result(true)));
    }

    @Test
    void starFieldsAreOptionalInJson() {
        JsonObject json = SmelterRecipe.CODEC.codec().encodeStart(JsonOps.INSTANCE, single()).getOrThrow()
                .getAsJsonObject();
        assertFalse(json.has("nether_star") || json.has("nether_star_count"));
        json.addProperty("nether_star", true);
        json.addProperty("nether_star_count", 6);
        assertEquals(new StarRule(true, Optional.of(6)),
                SmelterRecipe.CODEC.codec().parse(JsonOps.INSTANCE, json).getOrThrow().star());
    }
}
