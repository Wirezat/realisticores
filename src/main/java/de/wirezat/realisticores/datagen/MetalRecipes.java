package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.metal.Metal;
import de.wirezat.realisticores.smelter.SmelterRecipe;
import de.wirezat.realisticores.smelter.StarRule;
import de.wirezat.realisticores.smelter.Station;
import java.util.Optional;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/** Recipes that take the ores of the mod to nuggets: roasting, crucible, shaft furnace and the vanilla furnaces. */
final class MetalRecipes {
    private static final int ORES_PER_RUN = 4;
    private static final int RUN_TIME = 200;
    private static final int CAMPFIRE_TIME = 600;
    private static final int SMOKER_TIME = 200;

    private MetalRecipes() {
    }

    /**
     * Adds every metal recipe whose result needs no other mod.
     *
     * @param output recipe output
     */
    static void add(RecipeOutput output) {
        roasting(output);
        furnaces(output);
        blastFurnace(output);
        crucible(output);
        shaftFurnace(output);
    }

    /**
     * Adds the campfire and smoker recipes that roast ores.
     *
     * @param output recipe output
     */
    private static void roasting(RecipeOutput output) {
        roast(output, ModItems.CHALCOCITE, ModItems.ROASTED_CHALCOCITE);
        roast(output, ModItems.CHALCOPYRITE, ModItems.ROASTED_CHALCOPYRITE);
        roast(output, ModItems.RAW_LIMONITE, ModItems.ROASTED_LIMONITE);
        roast(output, ModItems.RAW_SIDERITE, ModItems.ROASTED_SIDERITE);
        roast(output, ModItems.GALENA, ModItems.ROASTED_GALENA);
        roast(output, ModItems.SPHALERITE, ModItems.ROASTED_SPHALERITE);
        roast(output, ModItems.PENTLANDITE, ModItems.ROASTED_PENTLANDITE);
        roast(output, ModItems.COBALTITE, ModItems.ROASTED_COBALTITE);
    }

    /**
     * Adds the ores the furnace and the blast furnace smelt, vanilla gold included.
     *
     * @param output recipe output
     */
    private static void furnaces(RecipeOutput output) {
        both(output, "malachite", ModItems.COPPER_NUGGET, 2, ModItems.MALACHITE);
        both(output, "azurite", ModItems.COPPER_NUGGET, 2, ModItems.AZURITE);
        both(output, "chalcocite", ModItems.COPPER_NUGGET, 3, ModItems.CHALCOCITE);
        both(output, "chalcopyrite", ModItems.COPPER_NUGGET, 1, ModItems.CHALCOPYRITE);
        both(output, "malachite_ore", ModItems.COPPER_NUGGET, 2, ModBlocks.MALACHITE_ORE);
        both(output, "azurite_ore", ModItems.COPPER_NUGGET, 2, ModBlocks.AZURITE_ORE);
        both(output, "chalcocite_ore", ModItems.COPPER_NUGGET, 3, ModBlocks.CHALCOCITE_ORE);
        both(output, "chalcopyrite_ore", ModItems.COPPER_NUGGET, 1, ModBlocks.POTASSIC_CHALCOPYRITE_ORE,
                ModBlocks.LEACHED_CHALCOPYRITE_ORE, ModBlocks.PHYLLIC_CHALCOPYRITE_ORE,
                ModBlocks.BRECCIA_CHALCOPYRITE_ORE);
        both(output, "cassiterite", Metal.TIN.nugget(), 3, ModItems.CASSITERITE);
        RecipeOutput vanilla = Recipes.withoutAdvancements(output);
        for (ItemLike gold : new ItemLike[] {Items.RAW_GOLD, Items.GOLD_ORE, Items.DEEPSLATE_GOLD_ORE}) {
            for (Furnace furnace : Furnace.values()) {
                furnace.recipe(new ItemStack(Items.GOLD_NUGGET, 3), gold).save(vanilla,
                        ResourceLocation.withDefaultNamespace("gold_ingot_from_" + furnace.id + "_" + path(gold)));
            }
        }
    }

    /**
     * Adds the ores only the blast furnace smelts.
     *
     * @param output recipe output
     */
    private static void blastFurnace(RecipeOutput output) {
        blast(output, ModItems.WOLFRAMITE, Metal.TUNGSTEN.nugget(), 4);
        blast(output, ModItems.SCHEELITE, Metal.TUNGSTEN.nugget(), 4);
        blast(output, ModItems.CHROMITE, Metal.CHROMIUM.nugget(), 4);
        blast(output, ModItems.BAUXITE, Metal.ALUMINUM.nugget(), 3);
        blast(output, ModItems.LITHIUM_SALT, Metal.LITHIUM.nugget(), 3);
        blast(output, ModItems.ZINNWALDITE, Metal.LITHIUM.nugget(), 1);
        blast(output, ModItems.MOLYBDENITE, Metal.MOLYBDENUM.nugget(), 4);
        blast(output, ModItems.RAW_URANIUM, Metal.URANIUM.nugget(), 6);
        blast(output, ModItems.SPERRYLITE, Metal.PLATINUM.nugget(), 4);
        blast(output, ModItems.NATIVE_PLATINUM, Metal.PLATINUM.nugget(), 6);
        blast(output, ModItems.ILMENITE, Metal.TITANIUM.nugget(), 3);
        blast(output, ModItems.RAW_OSMIUM, Metal.OSMIUM.nugget(), 6);
        blast(output, ModItems.RAW_IRIDIUM, Metal.IRIDIUM.nugget(), 6);
        blast(output, ModItems.ZIRCON, Metal.ZIRCONIUM.nugget(), 4);
        blast(output, ModItems.TITANOMAGNETITE, Items.IRON_NUGGET, 5);
        blast(output, ModBlocks.MAGNETITITE, Items.IRON_NUGGET, 5);
        blast(output, ModItems.RAW_RUNITE, Metal.RUNITE.nugget(), 6);
        blast(output, ModItems.RAW_ADAMANTITE, Metal.ADAMANTITE.nugget(), 6);
        blast(output, ModItems.RAW_ORICHALCUM, Metal.ORICHALCUM.nugget(), 4);
        blast(output, ModItems.RAW_UNOBTAINIUM, ModItems.UNOBTAINIUM, 1);
    }

    /**
     * Adds the crucible recipes.
     *
     * @param output recipe output
     */
    private static void crucible(RecipeOutput output) {
        crucible(output, ModItems.MALACHITE, null, ModItems.COPPER_NUGGET, 16);
        crucible(output, ModItems.AZURITE, null, ModItems.COPPER_NUGGET, 16);
        crucible(output, ModItems.ROASTED_CHALCOCITE, null, ModItems.COPPER_NUGGET, 24);
        crucible(output, ModItems.CASSITERITE, null, Metal.TIN.nugget(), 24);
        crucible(output, Items.RAW_GOLD, null, Items.GOLD_NUGGET, 24);
        crucible(output, ModItems.RAW_SILVER, null, Metal.SILVER.nugget(), 24);
        crucible(output, ModItems.ARSENOPYRITE, null, Metal.ARSENIC.nugget(), 16);
        crucible(output, ModItems.RAW_TRUESILVER, null, Metal.TRUESILVER.nugget(), 24);
        crucible(output, ModItems.RAW_BANGLUM, null, Metal.BANGLUM.nugget(), 16);
        crucible(output, ModItems.RAW_PROMETHEUM, null, Metal.PROMETHEUM.nugget(), 16);
        SizedIngredient coal = SizedIngredient.of(ItemTags.COALS, 1);
        crucible(output, ModItems.RAW_CARMOT, coal, Metal.CARMOT.nugget(), 16);
        crucible(output, ModItems.ROASTED_SPHALERITE, coal, Metal.ZINC.nugget(), 16);
        crucible(output, ModItems.ROASTED_COBALTITE, coal, Metal.COBALT.nugget(), 12);
        crucible(output, ModItems.ASBOLANE, coal, Metal.COBALT.nugget(), 12);
        crucible(output, ModItems.PYROLUSITE, coal, Metal.MANGANESE.nugget(), 16);
        crucible(output, ModItems.BRAUNITE, coal, Metal.MANGANESE.nugget(), 16);
        crucible(output, ModItems.WAD, coal, Metal.MANGANESE.nugget(), 12);
        smelter(output, Station.CRUCIBLE, "copper_ingot", SizedIngredient.of(Tags.Items.INGOTS_COPPER, 3),
                SizedIngredient.of(Recipes.tag("c:ingots/tin"), 1), new ItemStack(Metal.BRONZE.ingot().get(), 4),
                ItemStack.EMPTY);
        smelter(output, Station.CRUCIBLE, "iron_ingot", SizedIngredient.of(Tags.Items.INGOTS_IRON, 4), coal,
                new ItemStack(Metal.STEEL.ingot().get(), 4), ItemStack.EMPTY);
        smelter(output, Station.CRUCIBLE, "stibnite", ores(ModItems.STIBNITE),
                SizedIngredient.of(Tags.Items.INGOTS_IRON, 2), new ItemStack(Metal.ANTIMONY.nugget().get(), 24),
                new ItemStack(ModItems.SLAG.get()));
        smelter(output, Station.CRUCIBLE, "sperrylite", ores(ModItems.SPERRYLITE),
                SizedIngredient.of(ModItems.NITRATINE, 1), new ItemStack(Metal.PLATINUM.nugget().get(), 16),
                new ItemStack(Metal.PALLADIUM.nugget().get(), 4));
        smelter(output, Station.CRUCIBLE, "monazite", ores(ModItems.MONAZITE),
                SizedIngredient.of(ModItems.SULFUR, 1), new ItemStack(Metal.CERIUM.nugget().get(), 12),
                new ItemStack(Metal.THORIUM.nugget().get(), 4));
    }

    /**
     * Adds the shaft furnace recipes.
     *
     * @param output recipe output
     */
    private static void shaftFurnace(RecipeOutput output) {
        SizedIngredient sand = SizedIngredient.of(ItemTags.SAND, 1);
        shaft(output, ModItems.MALACHITE, sand, ModItems.COPPER_NUGGET, 20);
        shaft(output, ModItems.AZURITE, sand, ModItems.COPPER_NUGGET, 20);
        shaft(output, ModItems.ROASTED_CHALCOCITE, sand, ModItems.COPPER_NUGGET, 28);
        shaft(output, ModItems.CASSITERITE, sand, Metal.TIN.nugget(), 28);
        shaft(output, ModItems.ROASTED_CHALCOPYRITE, sand, ModItems.COPPER_NUGGET, 12);
        shaft(output, ModItems.RAW_HEMATITE, sand, ModItems.IRON_BLOOM, 3);
        shaft(output, ModItems.RAW_MAGNETITE, sand, ModItems.IRON_BLOOM, 3);
        shaft(output, ModItems.ROASTED_LIMONITE, sand, ModItems.IRON_BLOOM, 2);
        shaft(output, ModItems.ROASTED_SIDERITE, sand, ModItems.IRON_BLOOM, 2);
        shaft(output, ModItems.ROASTED_GALENA, sand, Metal.LEAD.nugget(), 24);
        shaft(output, ModItems.GARNIERITE, sand, Metal.NICKEL.nugget(), 12);
        shaft(output, ModItems.RAW_NICKEL_LIMONITE, sand, Metal.NICKEL.nugget(), 4);
        shaft(output, ModItems.ROASTED_PENTLANDITE, sand, Metal.NICKEL.nugget(), 12);
        shaft(output, ModItems.RAW_AQUARIUM, sand, Metal.AQUARIUM.nugget(), 16);
        shaft(output, ModItems.RAW_QUADRILLUM, sand, Metal.QUADRILLUM.nugget(), 16);
        shaft(output, ModItems.TITANOMAGNETITE, SizedIngredient.of(ModItems.SALT, 1), Metal.VANADIUM.nugget(), 4);
    }

    /**
     * Adds roasting of an ore on the campfire and in the smoker.
     *
     * @param output recipe output
     * @param ore the raw ore
     * @param roasted the roasted ore
     */
    private static void roast(RecipeOutput output, ItemLike ore, ItemLike roasted) {
        Ingredient ingredient = Ingredient.of(ore);
        SimpleCookingRecipeBuilder.campfireCooking(ingredient, RecipeCategory.MISC, roasted, 0.0F, CAMPFIRE_TIME)
                .unlockedBy("has_" + path(ore), InventoryChangeTrigger.TriggerInstance.hasItems(ore))
                .save(output, Recipes.id("campfire/" + path(roasted)));
        SimpleCookingRecipeBuilder.smoking(ingredient, RecipeCategory.MISC, roasted, 0.0F, SMOKER_TIME)
                .unlockedBy("has_" + path(ore), InventoryChangeTrigger.TriggerInstance.hasItems(ore))
                .save(output, Recipes.id("smoker/" + path(roasted)));
    }

    /**
     * Adds smelting and blasting of an ore into nuggets.
     *
     * @param output recipe output
     * @param source name of the ore in the recipe ids
     * @param nugget the nugget it yields
     * @param count nuggets per ore
     * @param ores items the recipes accept, the first one unlocks them
     */
    private static void both(RecipeOutput output, String source, ItemLike nugget, int count, ItemLike... ores) {
        for (Furnace furnace : Furnace.values()) {
            furnace.recipe(new ItemStack(nugget, count), ores)
                    .save(output, Recipes.id(path(nugget) + "_from_" + furnace.id + "_" + source));
        }
    }

    /**
     * Adds blasting of an ore into nuggets.
     *
     * @param output recipe output
     * @param ore the ore
     * @param nugget the nugget it yields
     * @param count nuggets per ore
     */
    private static void blast(RecipeOutput output, ItemLike ore, ItemLike nugget, int count) {
        Furnace.BLASTING.recipe(new ItemStack(nugget, count), ore)
                .save(output, Recipes.id(path(nugget) + "_from_blasting_" + path(ore)));
    }

    /**
     * Adds a crucible recipe without byproduct.
     *
     * @param output recipe output
     * @param ore the ore, four per run
     * @param secondary second input, or null if the recipe needs none
     * @param nugget the nugget it yields
     * @param count nuggets per run
     */
    private static void crucible(RecipeOutput output, ItemLike ore, SizedIngredient secondary, ItemLike nugget,
            int count) {
        smelter(output, Station.CRUCIBLE, path(ore), ores(ore), secondary, new ItemStack(nugget, count),
                ItemStack.EMPTY);
    }

    /**
     * Adds a shaft furnace recipe that leaves one slag.
     *
     * @param output recipe output
     * @param ore the ore, four per run
     * @param flux second input that binds the gangue
     * @param result the nugget or bloom it yields
     * @param count results per run
     */
    private static void shaft(RecipeOutput output, ItemLike ore, SizedIngredient flux, ItemLike result, int count) {
        smelter(output, Station.SHAFT_FURNACE, path(ore), ores(ore), flux, new ItemStack(result, count),
                new ItemStack(ModItems.SLAG.get()));
    }

    /**
     * Adds a recipe of the crucible or the shaft furnace.
     *
     * @param output recipe output
     * @param station furnace the recipe runs in
     * @param source name of the first input in the recipe id
     * @param primary first input
     * @param secondary second input, or null if the recipe needs none
     * @param result first output
     * @param byproduct second output, or an empty stack
     */
    private static void smelter(RecipeOutput output, Station station, String source, SizedIngredient primary,
            SizedIngredient secondary, ItemStack result, ItemStack byproduct) {
        output.accept(Recipes.id(station.getSerializedName() + "/" + source), new SmelterRecipe(station, primary,
                Optional.ofNullable(secondary), result, byproduct, RUN_TIME, StarRule.NONE), null);
    }

    /**
     * Counts the ores of one run.
     *
     * @param ore the ore
     * @return the input of one run
     */
    private static SizedIngredient ores(ItemLike ore) {
        return SizedIngredient.of(ore, ORES_PER_RUN);
    }

    /**
     * Names an item.
     *
     * @param item the item
     * @return the path of its id
     */
    private static String path(ItemLike item) {
        return BuiltInRegistries.ITEM.getKey(item.asItem()).getPath();
    }

    /** The two vanilla furnaces that smelt ores. */
    private enum Furnace {
        SMELTING("smelting", 200), BLASTING("blasting", 100);

        private static final float EXPERIENCE_PER_NUGGET = 0.1F;

        private final String id;
        private final int time;

        Furnace(String id, int time) {
            this.id = id;
            this.time = time;
        }

        /**
         * Starts a recipe of this furnace.
         *
         * @param result stack one ore yields
         * @param ores items the recipe accepts, the first one unlocks it
         * @return the recipe builder
         */
        SimpleCookingRecipeBuilder recipe(ItemStack result, ItemLike... ores) {
            Ingredient ingredient = Ingredient.of(ores);
            float experience = EXPERIENCE_PER_NUGGET * result.getCount();
            SimpleCookingRecipeBuilder builder = this == SMELTING
                    ? SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.MISC, result, experience, time)
                    : SimpleCookingRecipeBuilder.blasting(ingredient, RecipeCategory.MISC, result, experience, time);
            return builder.group(path(result.getItem()))
                    .unlockedBy("has_" + path(ores[0]), InventoryChangeTrigger.TriggerInstance.hasItems(ores[0]));
        }
    }
}
