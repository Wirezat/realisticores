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
import org.jetbrains.annotations.Nullable;

/** Recipes that take the ores of the mod to metal: roasting, the smelters and the vanilla furnaces. */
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
        phlegethonForge(output);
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
        smelter(output, Station.SHAFT_FURNACE, path(ModItems.ROASTED_GALENA), ores(ModItems.ROASTED_GALENA), sand,
                new ItemStack(Metal.LEAD.nugget().get(), 24), new ItemStack(Metal.SILVER.nugget().get(), 2));
        shaft(output, ModItems.GARNIERITE, sand, Metal.NICKEL.nugget(), 12);
        shaft(output, ModItems.RAW_NICKEL_LIMONITE, sand, Metal.NICKEL.nugget(), 4);
        shaft(output, ModItems.ROASTED_PENTLANDITE, sand, Metal.NICKEL.nugget(), 12);
        shaft(output, ModItems.RAW_AQUARIUM, sand, Metal.AQUARIUM.nugget(), 16);
        shaft(output, ModItems.RAW_QUADRILLUM, sand, Metal.QUADRILLUM.nugget(), 16);
        shaft(output, ModItems.TITANOMAGNETITE, SizedIngredient.of(ModItems.SALT, 1), Metal.VANADIUM.nugget(), 4);
    }

    /**
     * Adds the recipes of the phlegethon forge.
     *
     * @param output recipe output
     */
    private static void phlegethonForge(RecipeOutput output) {
        forge(output, false, Items.COPPER_INGOT, null, ModItems.MALACHITE);
        forge(output, false, Items.COPPER_INGOT, null, ModItems.AZURITE);
        forge(output, false, Items.COPPER_INGOT, null, ModItems.CHALCOCITE, ModItems.ROASTED_CHALCOCITE);
        forge(output, false, Items.COPPER_INGOT, null, ModItems.CHALCOPYRITE, ModItems.ROASTED_CHALCOPYRITE);
        forge(output, false, Metal.TIN.ingot(), null, ModItems.CASSITERITE);
        forge(output, false, Items.GOLD_INGOT, null, Items.RAW_GOLD);
        forge(output, false, Metal.SILVER.ingot(), null, ModItems.RAW_SILVER);
        forge(output, false, Metal.LEAD.ingot(), Metal.SILVER.nugget(), ModItems.GALENA, ModItems.ROASTED_GALENA);
        forge(output, false, Items.IRON_INGOT, null, ModItems.RAW_HEMATITE);
        forge(output, false, Items.IRON_INGOT, null, ModItems.RAW_MAGNETITE);
        forge(output, false, Items.IRON_INGOT, null, ModItems.RAW_LIMONITE, ModItems.ROASTED_LIMONITE);
        forge(output, false, Items.IRON_INGOT, null, ModItems.RAW_SIDERITE, ModItems.ROASTED_SIDERITE);
        forge(output, false, Items.IRON_INGOT, null, ModItems.RAW_METEORIC_IRON);
        forge(output, false, Items.IRON_INGOT, null, ModBlocks.MAGNETITITE);
        forge(output, false, Items.IRON_INGOT, Metal.VANADIUM.nugget(), ModItems.TITANOMAGNETITE);
        forge(output, false, Metal.MANGANESE.ingot(), null, ModItems.PYROLUSITE);
        forge(output, false, Metal.MANGANESE.ingot(), null, ModItems.BRAUNITE);
        forge(output, false, Metal.MANGANESE.ingot(), null, ModItems.WAD);
        forge(output, false, Metal.ZINC.ingot(), null, ModItems.SPHALERITE, ModItems.ROASTED_SPHALERITE);
        forge(output, false, Metal.ANTIMONY.ingot(), null, ModItems.STIBNITE);
        forge(output, false, Metal.ARSENIC.ingot(), null, ModItems.ARSENOPYRITE);
        forge(output, false, Metal.NICKEL.ingot(), null, ModItems.GARNIERITE);
        forge(output, false, Metal.NICKEL.ingot(), null, ModItems.PENTLANDITE, ModItems.ROASTED_PENTLANDITE);
        forge(output, false, Metal.NICKEL.ingot(), null, ModItems.RAW_NICKEL_LIMONITE);
        forge(output, false, Metal.COBALT.ingot(), null, ModItems.COBALTITE, ModItems.ROASTED_COBALTITE);
        forge(output, false, Metal.COBALT.ingot(), null, ModItems.ASBOLANE);
        forge(output, false, Metal.ALUMINUM.ingot(), null, ModItems.BAUXITE);
        forge(output, false, Metal.TITANIUM.ingot(), null, ModItems.ILMENITE);
        forge(output, false, Metal.CHROMIUM.ingot(), null, ModItems.CHROMITE);
        forge(output, false, Metal.TUNGSTEN.ingot(), null, ModItems.WOLFRAMITE);
        forge(output, false, Metal.TUNGSTEN.ingot(), null, ModItems.SCHEELITE);
        forge(output, false, Metal.MOLYBDENUM.ingot(), null, ModItems.MOLYBDENITE);
        forge(output, false, Metal.ZIRCONIUM.ingot(), null, ModItems.ZIRCON);
        forge(output, false, Metal.LITHIUM.ingot(), null, ModItems.LITHIUM_SALT);
        forge(output, false, Metal.LITHIUM.ingot(), null, ModItems.ZINNWALDITE);
        forge(output, false, Metal.PLATINUM.ingot(), null, ModItems.NATIVE_PLATINUM);
        forge(output, false, Metal.PLATINUM.ingot(), Metal.PALLADIUM.nugget(), ModItems.SPERRYLITE);
        forge(output, false, Metal.OSMIUM.ingot(), null, ModItems.RAW_OSMIUM);
        forge(output, false, Metal.IRIDIUM.ingot(), null, ModItems.RAW_IRIDIUM);
        forge(output, false, Metal.URANIUM.ingot(), null, ModItems.RAW_URANIUM);
        forge(output, false, Metal.CERIUM.ingot(), Metal.THORIUM.nugget(), ModItems.MONAZITE);
        forge(output, false, Metal.BANGLUM.ingot(), null, ModItems.RAW_BANGLUM);
        forge(output, false, Metal.AQUARIUM.ingot(), null, ModItems.RAW_AQUARIUM);
        forge(output, false, Metal.QUADRILLUM.ingot(), null, ModItems.RAW_QUADRILLUM);
        forge(output, false, Metal.PROMETHEUM.ingot(), null, ModItems.RAW_PROMETHEUM);
        forge(output, false, Metal.CARMOT.ingot(), null, ModItems.RAW_CARMOT);
        forge(output, false, Metal.RUNITE.ingot(), null, ModItems.RAW_RUNITE);
        forge(output, true, Metal.TRUESILVER.ingot(), null, ModItems.RAW_TRUESILVER);
        forge(output, true, Metal.ADAMANTITE.ingot(), null, ModItems.RAW_ADAMANTITE);
        forge(output, true, Metal.ORICHALCUM.ingot(), null, ModItems.RAW_ORICHALCUM);
        forge(output, true, ModItems.UNOBTAINIUM, null, ModItems.RAW_UNOBTAINIUM);
        SizedIngredient gold = SizedIngredient.of(Tags.Items.INGOTS_GOLD, 4);
        smelter(output, Station.PHLEGETHON_FORGE, "ancient_debris", ores(Items.ANCIENT_DEBRIS), gold,
                new ItemStack(Items.NETHERITE_INGOT), new ItemStack(Items.NETHERITE_SCRAP));
        smelter(output, Station.PHLEGETHON_FORGE, "netherite_scrap", ores(Items.NETHERITE_SCRAP), gold,
                new ItemStack(Items.NETHERITE_INGOT), ItemStack.EMPTY);
        smelter(output, Station.PHLEGETHON_FORGE, "slag", ores(ModItems.SLAG), null,
                new ItemStack(Items.IRON_NUGGET, 3), ItemStack.EMPTY);
    }

    /**
     * Adds a recipe of the phlegethon forge that turns every ore into a whole ingot.
     *
     * @param output recipe output
     * @param star whether the forge needs a nether star
     * @param result the ingot, one per ore
     * @param byproduct second result, one per ore, or null without one
     * @param ores items the recipe accepts, the first one names it
     */
    private static void forge(RecipeOutput output, boolean star, ItemLike result, @Nullable ItemLike byproduct,
            ItemLike... ores) {
        smelter(output, Station.PHLEGETHON_FORGE, path(ores[0]),
                new SizedIngredient(Ingredient.of(ores), ORES_PER_RUN), null, new ItemStack(result, ORES_PER_RUN),
                byproduct == null ? ItemStack.EMPTY : new ItemStack(byproduct, ORES_PER_RUN),
                new StarRule(star, Optional.empty()));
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
     * Adds a smelter recipe that ignores the nether star.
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
        smelter(output, station, source, primary, secondary, result, byproduct, StarRule.NONE);
    }

    /**
     * Adds a smelter recipe.
     *
     * @param output recipe output
     * @param station furnace the recipe runs in
     * @param source name of the first input in the recipe id
     * @param primary first input
     * @param secondary second input, or null if the recipe needs none
     * @param result first output
     * @param byproduct second output, or an empty stack
     * @param star what a nether star changes
     */
    private static void smelter(RecipeOutput output, Station station, String source, SizedIngredient primary,
            SizedIngredient secondary, ItemStack result, ItemStack byproduct, StarRule star) {
        output.accept(Recipes.id(station.getSerializedName() + "/" + source), new SmelterRecipe(station, primary,
                Optional.ofNullable(secondary), result, byproduct, RUN_TIME, star), null);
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
