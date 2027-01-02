package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.casting.Mold;
import de.wirezat.realisticores.indicator.PanTiers;
import de.wirezat.realisticores.metal.Metal;
import de.wirezat.realisticores.ophiolite.RefiningCondition;
import de.wirezat.realisticores.press.PressRecipe;
import java.util.concurrent.CompletableFuture;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.recipes.SingleItemRecipeBuilder;
import net.minecraft.data.recipes.SmithingTransformRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.jetbrains.annotations.Nullable;

/** Storage, tool, smelting and crystal press recipes of the mod, and the vanilla recipes it opens to all coals. */
final class Recipes extends RecipeProvider {
    private static final float INGOT_EXPERIENCE = 0.7F;
    private static final int SMELTING_TIME = 200;
    private static final int BLASTING_TIME = 100;
    private static final float GRAPHITE_EXPERIENCE = 0.2F;
    private static final int GRAPHITE_TIME = 800;

    /**
     * Creates the provider.
     *
     * @param output target pack
     * @param registries registries of the generated pack
     */
    Recipes(PackOutput output, CompletableFuture<HolderLookup.Provider> registries) {
        super(output, registries);
    }

    @Override
    protected void buildRecipes(RecipeOutput output) {
        for (Resources.Resource resource : Resources.RESOURCES) {
            nineBlockStorageRecipes(output, RecipeCategory.MISC, resource.item(), RecipeCategory.BUILDING_BLOCKS,
                    resource.block(), id(getItemName(resource.block())).toString(), null,
                    id(getItemName(resource.item()) + "_from_block").toString(), null);
        }
        for (Metal metal : Metal.values()) {
            nuggetRecipes(output, metal.nugget(), metal.ingot());
            nineBlockStorageRecipes(output, RecipeCategory.MISC, metal.ingot(), RecipeCategory.BUILDING_BLOCKS,
                    metal.block(), id(getItemName(metal.block())).toString(), null,
                    id(metal.ingotId() + "_from_block").toString(), metal.ingotId());
        }
        nuggetRecipes(output, ModItems.COPPER_NUGGET, Items.COPPER_INGOT);
        MetalRecipes.add(output);
        smelt(output.withConditions(new RefiningCondition("iridium")), Ingredient.of(ModItems.OSMIRIDIUM),
                ModItems.RAW_IRIDIUM, "osmiridium", ModItems.OSMIRIDIUM);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.RAW_OSMIUM)
                .requires(ModItems.OSMIRIDIUM)
                .requires(ModItems.NITRATINE)
                .unlockedBy("has_osmiridium", has(ModItems.OSMIRIDIUM))
                .save(output.withConditions(new RefiningCondition("osmium")), id("raw_osmium"));
        SingleItemRecipeBuilder.stonecutting(Ingredient.of(ModBlocks.VEIN_QUARTZ), RecipeCategory.BUILDING_BLOCKS,
                        Items.QUARTZ_BLOCK)
                .unlockedBy("has_vein_quartz", has(ModBlocks.VEIN_QUARTZ))
                .save(output, id("quartz_block_from_vein_quartz_stonecutting"));
        graphite(output, "c:storage_blocks/coal", 2, "graphite_from_coal_block");
        graphite(output, "c:storage_blocks/anthracite", 4, "graphite_from_anthracite_block");
        pan(output, ModItems.WOODEN_PAN, ItemTags.PLANKS, "has_planks");
        pan(output, ModItems.STONE_PAN, ItemTags.STONE_TOOL_MATERIALS, "has_stone_tool_material");
        pan(output, ModItems.BRONZE_PAN, PanTiers.BRONZE_INGOTS, "has_bronze_ingot");
        pan(output, ModItems.IRON_PAN, Tags.Items.INGOTS_IRON, "has_iron_ingot");
        pan(output, ModItems.STEEL_PAN, PanTiers.STEEL_INGOTS, "has_steel_ingot");
        pan(output, ModItems.GOLDEN_PAN, Tags.Items.INGOTS_GOLD, "has_gold_ingot");
        pan(output, ModItems.DIAMOND_PAN, Tags.Items.GEMS_DIAMOND, "has_diamond");
        SmithingTransformRecipeBuilder.smithing(Ingredient.of(Items.NETHERITE_UPGRADE_SMITHING_TEMPLATE),
                        Ingredient.of(ModItems.DIAMOND_PAN), Ingredient.of(Tags.Items.INGOTS_NETHERITE),
                        RecipeCategory.TOOLS, ModItems.NETHERITE_PAN.get())
                .unlocks("has_netherite_ingot", has(Tags.Items.INGOTS_NETHERITE))
                .save(output, id("netherite_pan_smithing"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.CRYSTAL_PRESS)
                .define('I', Items.IRON_BLOCK)
                .define('A', Items.ANVIL)
                .define('P', Items.PISTON)
                .define('B', Items.BLAST_FURNACE)
                .pattern("IAI")
                .pattern("PBP")
                .pattern("IAI")
                .unlockedBy("has_blast_furnace", has(Items.BLAST_FURNACE))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.CRUCIBLE)
                .define('B', Items.BRICK)
                .define('F', Items.FURNACE)
                .pattern("B B")
                .pattern("BFB")
                .pattern("BBB")
                .unlockedBy("has_brick", has(Items.BRICK))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.SHAFT_FURNACE)
                .define('I', tag("c:ingots/bronze"))
                .define('B', Items.BRICK)
                .define('L', Items.LEATHER)
                .pattern("III")
                .pattern("BLB")
                .pattern("IBI")
                .unlockedBy("has_bronze_ingot", has(tag("c:ingots/bronze")))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.PHLEGETHON_FORGE)
                .define('N', Items.NETHER_BRICKS)
                .define('R', Items.RED_NETHER_BRICKS)
                .define('P', Items.BLAZE_POWDER)
                .define('S', ModBlocks.SHAFT_FURNACE)
                .define('L', Items.LAVA_BUCKET)
                .pattern("NPR")
                .pattern("PSP")
                .pattern("RLN")
                .unlockedBy("has_shaft_furnace", has(ModBlocks.SHAFT_FURNACE))
                .save(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.TUNDISH)
                .define('B', tag("c:ingots/bronze"))
                .define('K', Tags.Items.BRICKS_NORMAL)
                .pattern("B B")
                .pattern("B B")
                .pattern("KBK")
                .unlockedBy("has_bronze_ingot", has(tag("c:ingots/bronze")))
                .save(output);
        mold(output, Mold.NUGGET, "bronze", Tags.Items.NUGGETS_IRON);
        mold(output, Mold.BUCKET, "bronze", Tags.Items.BUCKETS_EMPTY);
        mold(output, Mold.INGOT, "steel", Tags.Items.INGOTS_IRON);
        mold(output, Mold.BLOCK, "steel", Tags.Items.STORAGE_BLOCKS_IRON);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.BRONZE_ANVIL)
                .define('B', tag("c:storage_blocks/bronze"))
                .define('I', tag("c:ingots/bronze"))
                .pattern("BBB")
                .pattern(" I ")
                .pattern("III")
                .unlockedBy("has_bronze_ingot", has(tag("c:ingots/bronze")))
                .save(output);
        press(output, "crystal_press_graphite", ModItems.GRAPHITE, 9, Tags.Items.INGOTS_IRON, 1, 4800);
        press(output, "crystal_press_graphite_block", ModBlocks.GRAPHITE_BLOCK, 1, Tags.Items.INGOTS_IRON, 1, 4800);
        press(output, "crystal_press_graphite_chromite", ModItems.GRAPHITE, 36, tag("c:raw_materials/chromite"), 6,
                21600);
        press(output, "crystal_press_graphite_block_chromite", ModBlocks.GRAPHITE_BLOCK, 4,
                tag("c:raw_materials/chromite"), 6, 21600);
        press(output, "crystal_press_graphite_ilmenite", ModItems.GRAPHITE, 36, tag("c:raw_materials/ilmenite"), 9,
                32400);
        press(output, "crystal_press_graphite_block_ilmenite", ModBlocks.GRAPHITE_BLOCK, 4,
                tag("c:raw_materials/ilmenite"), 9, 32400);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, ModItems.FIELD_BOOK)
                .requires(Items.BOOK)
                .requires(Items.GRAVEL)
                .unlockedBy("has_book", has(Items.BOOK))
                .save(output);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, ModItems.PYRITE_STRIKER)
                .requires(ModItems.PYRITE)
                .requires(Items.FLINT)
                .unlockedBy("has_pyrite", has(ModItems.PYRITE))
                .save(output);
        RecipeOutput vanilla = withoutAdvancements(output);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Items.TORCH, 4)
                .define('X', ItemTags.COALS)
                .define('#', Tags.Items.RODS_WOODEN)
                .pattern("X")
                .pattern("#")
                .unlockedBy("has_coal", has(ItemTags.COALS))
                .save(vanilla, ResourceLocation.withDefaultNamespace("torch"));
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, Items.SOUL_TORCH, 4)
                .define('X', ItemTags.COALS)
                .define('#', Tags.Items.RODS_WOODEN)
                .define('S', ItemTags.SOUL_FIRE_BASE_BLOCKS)
                .pattern("X")
                .pattern("#")
                .pattern("S")
                .unlockedBy("has_coal", has(ItemTags.COALS))
                .save(vanilla, ResourceLocation.withDefaultNamespace("soul_torch"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.FIRE_CHARGE, 3)
                .requires(Items.GUNPOWDER)
                .requires(Items.BLAZE_POWDER)
                .requires(ItemTags.COALS)
                .unlockedBy("has_coal", has(ItemTags.COALS))
                .save(vanilla, ResourceLocation.withDefaultNamespace("fire_charge"));
    }

    /**
     * Adds crafting of nine nuggets into an ingot and back.
     *
     * @param output recipe output
     * @param nugget nugget-sized piece of the metal
     * @param ingot ingot-sized piece of the metal
     */
    private static void nuggetRecipes(RecipeOutput output, ItemLike nugget, ItemLike ingot) {
        String ingotName = getItemName(ingot);
        nineBlockStorageRecipes(output, RecipeCategory.MISC, nugget, RecipeCategory.MISC, ingot,
                id(ingotName + "_from_nuggets").toString(), ingotName, id(getItemName(nugget)).toString(), null);
    }

    /**
     * Adds smelting and blasting of a metal source into its metal, grouped with the other recipes for that metal.
     *
     * @param output recipe output
     * @param ingredient the metal source
     * @param ingot the ingot or raw metal it yields
     * @param name name of the source in the recipe ids
     * @param unlock item whose pickup unlocks the recipes
     */
    private static void smelt(RecipeOutput output, Ingredient ingredient, ItemLike ingot, String name,
            ItemLike unlock) {
        String group = getItemName(ingot);
        SimpleCookingRecipeBuilder.smelting(ingredient, RecipeCategory.MISC, ingot, INGOT_EXPERIENCE, SMELTING_TIME)
                .group(group).unlockedBy(getHasName(unlock), has(unlock))
                .save(output, id(group + "_from_smelting_" + name));
        SimpleCookingRecipeBuilder.blasting(ingredient, RecipeCategory.MISC, ingot, INGOT_EXPERIENCE, BLASTING_TIME)
                .group(group).unlockedBy(getHasName(unlock), has(unlock))
                .save(output, id(group + "_from_blasting_" + name));
    }

    /**
     * Adds blasting of a coal storage block into graphite.
     *
     * @param output recipe output
     * @param blocks tag of the storage blocks
     * @param count graphite per block
     * @param name recipe id
     */
    private static void graphite(RecipeOutput output, String blocks, int count, String name) {
        SimpleCookingRecipeBuilder.generic(Ingredient.of(tag(blocks)), RecipeCategory.MISC,
                new ItemStack(ModItems.GRAPHITE.get(), count), GRAPHITE_EXPERIENCE, GRAPHITE_TIME,
                RecipeSerializer.BLASTING_RECIPE, BlastingRecipe::new)
                .unlockedBy("has_storage_block", has(tag(blocks)))
                .save(output, id(name));
    }

    /**
     * Adds the crafting recipe of a pan: three pieces of its material and a stick.
     *
     * @param output recipe output
     * @param pan the crafted pan
     * @param material tag of the material
     * @param unlock name of the criterion that unlocks the recipe
     */
    private static void pan(RecipeOutput output, ItemLike pan, TagKey<Item> material, String unlock) {
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, pan)
                .define('M', material)
                .define('S', Tags.Items.RODS_WOODEN)
                .pattern("  S")
                .pattern("M M")
                .pattern(" M ")
                .unlockedBy(unlock, has(material))
                .save(output);
    }

    /**
     * Adds the recipe of a mold.
     *
     * @param output sink for the generated recipes
     * @param mold what it casts
     * @param metal metal it is made of
     * @param shape what is pressed into it
     */
    private static void mold(RecipeOutput output, Mold mold, String metal, TagKey<Item> shape) {
        TagKey<Item> ingot = tag("c:ingots/" + metal);
        ShapedRecipeBuilder.shaped(RecipeCategory.MISC, ModBlocks.MOLDS.get(mold))
                .define('M', ingot)
                .define('X', shape)
                .pattern("MXM")
                .pattern("MMM")
                .unlockedBy("has_" + metal + "_ingot", has(ingot))
                .save(output);
    }

    /**
     * Adds a crystal press recipe that turns graphite into diamonds.
     *
     * @param output recipe output
     * @param name recipe id
     * @param material graphite item or block
     * @param materialCount material items per run
     * @param catalyst tag of the catalyst consumed per run
     * @param diamonds diamonds per run
     * @param time duration of a run in ticks
     */
    private static void press(RecipeOutput output, String name, ItemLike material, int materialCount,
            TagKey<Item> catalyst, int diamonds, int time) {
        output.accept(id(name), new PressRecipe(Ingredient.of(material), materialCount, Ingredient.of(catalyst),
                new ItemStack(Items.DIAMOND, diamonds), time), null);
    }

    /**
     * Wraps an output so recipes replacing vanilla ones keep the vanilla advancements.
     *
     * @param output recipe output
     * @return output that drops the advancement of each recipe
     */
    static RecipeOutput withoutAdvancements(RecipeOutput output) {
        return new RecipeOutput() {
            @Override
            public Advancement.Builder advancement() {
                return output.advancement();
            }

            @Override
            public void accept(ResourceLocation id, Recipe<?> recipe, @Nullable AdvancementHolder advancement,
                    ICondition... conditions) {
                output.accept(id, recipe, null, conditions);
            }
        };
    }

    /**
     * Names a recipe of the mod.
     *
     * @param name recipe name
     * @return the recipe id in the mod's namespace
     */
    static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, name);
    }

    /**
     * Names an item tag.
     *
     * @param id tag id such as {@code c:raw_materials/chromite}
     * @return the tag key
     */
    static TagKey<Item> tag(String id) {
        return TagKey.create(Registries.ITEM, ResourceLocation.parse(id));
    }
}
