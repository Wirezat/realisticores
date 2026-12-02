package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.press.PressRecipe;
import it.unimi.dsi.fastutil.ints.IntList;
import java.util.concurrent.CompletableFuture;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.RecipeOutput;
import net.minecraft.data.recipes.RecipeProvider;
import net.minecraft.data.recipes.ShapedRecipeBuilder;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.data.recipes.SimpleCookingRecipeBuilder;
import net.minecraft.data.recipes.SingleItemRecipeBuilder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.item.component.FireworkExplosion;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.level.ItemLike;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.jetbrains.annotations.Nullable;

/** Crafting, smelting and press recipes of the mod, and the vanilla recipes it opens to all coals. */
final class Recipes extends RecipeProvider {
    private static final float INGOT_EXPERIENCE = 0.7F;
    private static final int SMELTING_TIME = 200;
    private static final int BLASTING_TIME = 100;
    private static final float GRAPHITE_EXPERIENCE = 0.2F;
    private static final int GRAPHITE_TIME = 800;
    private static final int LEAN_NUGGETS = 5;
    private static final int SAL_AMMONIAC_BONE_MEAL = 2;
    private static final float BRICK_EXPERIENCE = 0.3F;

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
        Ingredient ironstone = Ingredient.of(ModBlocks.SHALE_IRONSTONE_ORE, ModBlocks.MUDSTONE_IRONSTONE_ORE,
                ModBlocks.BLACKBAND_IRONSTONE, ModBlocks.CLAY_IRONSTONE_ORE, ModBlocks.TACONITE_SIDERITE_ORE);
        smelt(output, ironstone, Items.IRON_INGOT, "ironstone_ore", ModBlocks.SHALE_IRONSTONE_ORE);
        smelt(output, Ingredient.of(ModItems.RAW_SIDERITE), Items.IRON_INGOT, "raw_siderite", ModItems.RAW_SIDERITE);
        smelt(output, Ingredient.of(ModItems.RAW_LIMONITE), Items.IRON_INGOT, "raw_limonite", ModItems.RAW_LIMONITE);
        smelt(output, Ingredient.of(ModBlocks.BOG_IRON_ORE, ModBlocks.GRASSY_BOG_IRON_ORE, ModBlocks.LAKE_IRON_ORE),
                Items.IRON_INGOT, "bog_iron_ore", ModBlocks.BOG_IRON_ORE);
        bogIronUses(output);
        coalBasinUses(output);
        ironFormationUses(output);
        greisenUses(output);
        veinUses(output);
        lateriteUses(output);
        evaporiteUses(output);
        beachPlacerUses(output);
        porphyryUses(output);
        kimberliteUses(output);
        Ingredient copperOres = Ingredient.of(ModBlocks.MALACHITE_ORE, ModBlocks.AZURITE_ORE,
                ModBlocks.LEACHED_CHALCOPYRITE_ORE, ModBlocks.POTASSIC_CHALCOPYRITE_ORE,
                ModBlocks.PHYLLIC_CHALCOPYRITE_ORE, ModBlocks.BRECCIA_CHALCOPYRITE_ORE, ModBlocks.CHALCOCITE_ORE);
        smelt(output, copperOres, Items.COPPER_INGOT, "porphyry_copper_ore", ModBlocks.POTASSIC_CHALCOPYRITE_ORE);
        smelt(output, Ingredient.of(ModItems.MALACHITE), Items.COPPER_INGOT, "malachite", ModItems.MALACHITE);
        smelt(output, Ingredient.of(ModItems.AZURITE), Items.COPPER_INGOT, "azurite", ModItems.AZURITE);
        smelt(output, Ingredient.of(ModItems.CHALCOPYRITE), Items.COPPER_INGOT, "chalcopyrite", ModItems.CHALCOPYRITE);
        smelt(output, Ingredient.of(ModItems.CHALCOCITE), Items.COPPER_INGOT, "chalcocite", ModItems.CHALCOCITE);
        graphite(output, "c:storage_blocks/coal", 2, "graphite_from_coal_block");
        graphite(output, "c:storage_blocks/anthracite", 4, "graphite_from_anthracite_block");
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, ModItems.IRON_PAN)
                .define('I', Tags.Items.INGOTS_IRON)
                .pattern("I I")
                .pattern(" I ")
                .unlockedBy("has_iron_ingot", has(Tags.Items.INGOTS_IRON))
                .save(output);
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
     * Adds the uses of the coal basin finds: uranium tinting glass, sal ammoniac as fertilizer, fireclay fired to
     * bricks.
     *
     * @param output recipe sink
     */
    private static void coalBasinUses(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, Items.LIME_STAINED_GLASS, 8)
                .define('G', Items.GLASS)
                .define('U', ModItems.RAW_URANIUM)
                .pattern("GGG")
                .pattern("GUG")
                .pattern("GGG")
                .unlockedBy("has_raw_uranium", has(ModItems.RAW_URANIUM))
                .save(output, id("lime_stained_glass_from_raw_uranium"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.BONE_MEAL, SAL_AMMONIAC_BONE_MEAL)
                .requires(ModItems.SAL_AMMONIAC)
                .unlockedBy("has_sal_ammoniac", has(ModItems.SAL_AMMONIAC))
                .save(output, id("bone_meal_from_sal_ammoniac"));
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModBlocks.FIRECLAY), RecipeCategory.BUILDING_BLOCKS,
                        Items.BRICKS, BRICK_EXPERIENCE, SMELTING_TIME)
                .unlockedBy("has_fireclay", has(ModBlocks.FIRECLAY))
                .save(output, id("bricks_from_smelting_fireclay"));
    }

    /**
     * Adds the use of the kimberlite finds: pyrope garnet as abrasive in the grindstone.
     *
     * @param output recipe sink
     */
    private static void kimberliteUses(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Items.GRINDSTONE)
                .define('I', Tags.Items.RODS_WOODEN)
                .define('P', ModItems.PYROPE)
                .define('#', ItemTags.PLANKS)
                .pattern("IPI")
                .pattern("# #")
                .unlockedBy("has_pyrope", has(ModItems.PYROPE))
                .save(output, id("grindstone_from_pyrope"));
    }

    /**
     * Adds the uses of the porphyry finds: molybdenum steel saving iron in the anvil, tourmaline as pressure gauge.
     *
     * @param output recipe sink
     */
    private static void porphyryUses(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Items.ANVIL)
                .define('I', Items.IRON_BLOCK)
                .define('M', ModItems.MOLYBDENITE)
                .define('i', Tags.Items.INGOTS_IRON)
                .pattern("IMI")
                .pattern(" i ")
                .pattern("iii")
                .unlockedBy("has_molybdenite", has(ModItems.MOLYBDENITE))
                .save(output, id("anvil_from_molybdenite"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.REDSTONE, Items.HEAVY_WEIGHTED_PRESSURE_PLATE)
                .requires(Items.STONE_PRESSURE_PLATE)
                .requires(Tags.Items.INGOTS_IRON)
                .requires(ModItems.TOURMALINE)
                .unlockedBy("has_tourmaline", has(ModItems.TOURMALINE))
                .save(output, id("heavy_weighted_pressure_plate_from_tourmaline"));
    }

    /**
     * Adds the uses of the bog iron finds: ochre, wad and vivianite as pigments, wad tinting glass, pyrite for fire.
     *
     * @param output recipe sink
     */
    private static void bogIronUses(RecipeOutput output) {
        dye(output, ModItems.OCHRE, Items.YELLOW_DYE, 1);
        dye(output, ModItems.WAD, Items.BLACK_DYE, 1);
        dye(output, ModItems.VIVIANITE, Items.BLUE_DYE, 2);
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModItems.OCHRE), RecipeCategory.MISC, Items.RED_DYE, 0.1F,
                        SMELTING_TIME)
                .unlockedBy("has_ochre", has(ModItems.OCHRE))
                .save(output, id("red_dye_from_smelting_ochre"));
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, Items.PURPLE_STAINED_GLASS, 8)
                .define('G', Items.GLASS)
                .define('W', ModItems.WAD)
                .pattern("GGG")
                .pattern("GWG")
                .pattern("GGG")
                .unlockedBy("has_wad", has(ModItems.WAD))
                .save(output, id("purple_stained_glass_from_wad"));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.TOOLS, ModItems.PYRITE_STRIKER)
                .requires(ModItems.PYRITE)
                .requires(Items.FLINT)
                .unlockedBy("has_pyrite", has(ModItems.PYRITE))
                .save(output);
    }

    /**
     * Adds a shapeless recipe turning a pigment into a vanilla dye.
     *
     * @param output recipe sink
     * @param pigment mineral item
     * @param dye vanilla dye it makes
     * @param count number of dyes from one pigment
     */
    private static void dye(RecipeOutput output, ItemLike pigment, ItemLike dye, int count) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, dye, count)
                .requires(pigment)
                .unlockedBy("has_" + getItemName(pigment), has(pigment))
                .save(output, id(getItemName(dye) + "_from_" + getItemName(pigment)));
    }

    /**
     * Adds smelting and blasting of a metal source into the vanilla ingot, grouped with the vanilla recipes.
     *
     * @param output recipe output
     * @param ingredient the metal source
     * @param ingot the vanilla ingot it yields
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
     * Gives the granite greisen finds their vanilla uses: dyes, arrows of poison from arsenic, a red firework star
     * from lithium, topaz as spyglass lens and sphalerite roasted to zinc white.
     *
     * @param output recipe sink
     */
    private static void greisenUses(RecipeOutput output) {
        dye(output, ModItems.CASSITERITE, Items.BROWN_DYE, 1);
        dye(output, ModItems.WOLFRAMITE, Items.BLACK_DYE, 1);
        dye(output, ModItems.FLUORITE, Items.PURPLE_DYE, 1);
        dye(output, ModItems.SCHEELITE, Items.LIGHT_BLUE_DYE, 1);
        ItemStack poison = PotionContents.createItemStack(Items.TIPPED_ARROW, Potions.POISON);
        poison.setCount(8);
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, poison)
                .define('A', Items.ARROW)
                .define('S', ModItems.ARSENOPYRITE)
                .pattern("AAA")
                .pattern("ASA")
                .pattern("AAA")
                .unlockedBy("has_arsenopyrite", has(ModItems.ARSENOPYRITE))
                .save(output, id("poison_arrows_from_arsenopyrite"));
        ItemStack star = new ItemStack(Items.FIREWORK_STAR);
        star.set(DataComponents.FIREWORK_EXPLOSION, new FireworkExplosion(FireworkExplosion.Shape.SMALL_BALL,
                IntList.of(DyeColor.RED.getFireworkColor()), IntList.of(), false, false));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, star)
                .requires(Items.GUNPOWDER)
                .requires(ModItems.ZINNWALDITE)
                .unlockedBy("has_zinnwaldite", has(ModItems.ZINNWALDITE))
                .save(output, id("red_firework_star_from_zinnwaldite"));
        ShapedRecipeBuilder.shaped(RecipeCategory.TOOLS, Items.SPYGLASS)
                .define('T', ModItems.TOPAZ)
                .define('C', Tags.Items.INGOTS_COPPER)
                .pattern("T")
                .pattern("C")
                .pattern("C")
                .unlockedBy("has_topaz", has(ModItems.TOPAZ))
                .save(output, id("spyglass_from_topaz"));
        Ingredient sphalerite = Ingredient.of(ModItems.SPHALERITE);
        SimpleCookingRecipeBuilder.smelting(sphalerite, RecipeCategory.MISC, Items.WHITE_DYE, 0.1F, SMELTING_TIME)
                .unlockedBy("has_sphalerite", has(ModItems.SPHALERITE))
                .save(output, id("white_dye_from_smelting_sphalerite"));
        SimpleCookingRecipeBuilder.blasting(sphalerite, RecipeCategory.MISC, Items.WHITE_DYE, 0.1F, BLASTING_TIME)
                .unlockedBy("has_sphalerite", has(ModItems.SPHALERITE))
                .save(output, id("white_dye_from_blasting_sphalerite"));
    }

    /**
     * Adds the vanilla uses of the vein minerals and the cut of vein quartz.
     *
     * @param output recipe output
     */
    private static void veinUses(RecipeOutput output) {
        dye(output, ModItems.STIBNITE, Items.BLACK_DYE, 1);
        dye(output, ModItems.GALENA, Items.GRAY_DYE, 1);
        SingleItemRecipeBuilder.stonecutting(Ingredient.of(ModBlocks.VEIN_QUARTZ), RecipeCategory.BUILDING_BLOCKS,
                        Items.QUARTZ_BLOCK)
                .unlockedBy("has_vein_quartz", has(ModBlocks.VEIN_QUARTZ))
                .save(output, id("quartz_block_from_vein_quartz_stonecutting"));
    }

    /**
     * Gives the laterite finds their vanilla uses: limonite to iron, bauxite lining a blast furnace, a nickel steel
     * shield, garnierite and asbolane as dyes and asbolane tinting glass cobalt blue.
     *
     * @param output recipe output
     */
    private static void lateriteUses(RecipeOutput output) {
        smelt(output, Ingredient.of(ModItems.RAW_NICKEL_LIMONITE), Items.IRON_INGOT, "raw_nickel_limonite",
                ModItems.RAW_NICKEL_LIMONITE);
        smelt(output, Ingredient.of(ModBlocks.LATERITE_IRON_ORE, ModBlocks.NICKEL_LIMONITE_ORE), Items.IRON_INGOT,
                "laterite_ore", ModBlocks.LATERITE_IRON_ORE);
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Items.BLAST_FURNACE)
                .define('I', Tags.Items.INGOTS_IRON)
                .define('X', Items.FURNACE)
                .define('B', ModItems.BAUXITE)
                .pattern("III")
                .pattern("IXI")
                .pattern("BBB")
                .unlockedBy("has_bauxite", has(ModItems.BAUXITE))
                .save(output, id("blast_furnace_from_bauxite"));
        ShapedRecipeBuilder.shaped(RecipeCategory.COMBAT, Items.SHIELD)
                .define('W', ItemTags.PLANKS)
                .define('o', ModItems.RAW_NICKEL_LIMONITE)
                .pattern("WoW")
                .pattern("WWW")
                .pattern(" W ")
                .unlockedBy("has_raw_nickel_limonite", has(ModItems.RAW_NICKEL_LIMONITE))
                .save(output, id("shield_from_raw_nickel_limonite"));
        dye(output, ModItems.GARNIERITE, Items.GREEN_DYE, 2);
        dye(output, ModItems.ASBOLANE, Items.BLUE_DYE, 1);
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, Items.BLUE_STAINED_GLASS, 8)
                .define('G', Items.GLASS)
                .define('A', ModItems.ASBOLANE)
                .pattern("GGG")
                .pattern("GAG")
                .pattern("GGG")
                .unlockedBy("has_asbolane", has(ModItems.ASBOLANE))
                .save(output, id("blue_stained_glass_from_asbolane"));
    }

    /**
     * Gives the evaporite finds their vanilla uses: salt curing flesh to leather, gypsum as white pigment and
     * burnt to anhydrite, sylvite as potash fertilizer, black powder from sulfur and nitratine, lithium colouring a
     * firework star red.
     *
     * @param output recipe sink
     */
    private static void evaporiteUses(RecipeOutput output) {
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.LEATHER)
                .requires(Items.ROTTEN_FLESH, 4)
                .requires(ModItems.SALT)
                .unlockedBy("has_salt", has(ModItems.SALT))
                .save(output, id("leather_from_salt"));
        dye(output, ModBlocks.GYPSUM, Items.WHITE_DYE, 2);
        SimpleCookingRecipeBuilder.smelting(Ingredient.of(ModBlocks.GYPSUM), RecipeCategory.BUILDING_BLOCKS,
                        ModBlocks.ANHYDRITE, 0.1F, SMELTING_TIME)
                .unlockedBy("has_gypsum", has(ModBlocks.GYPSUM))
                .save(output, id("anhydrite_from_smelting_gypsum"));
        dye(output, ModItems.SYLVITE, Items.BONE_MEAL, 3);
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, Items.GUNPOWDER, 3)
                .requires(ModItems.SULFUR)
                .requires(ModItems.NITRATINE)
                .requires(Items.CHARCOAL)
                .unlockedBy("has_sulfur", has(ModItems.SULFUR))
                .save(output, id("gunpowder_from_sulfur_and_nitratine"));
        ItemStack star = new ItemStack(Items.FIREWORK_STAR);
        star.set(DataComponents.FIREWORK_EXPLOSION, new FireworkExplosion(FireworkExplosion.Shape.SMALL_BALL,
                IntList.of(DyeColor.RED.getFireworkColor()), IntList.of(), false, false));
        ShapelessRecipeBuilder.shapeless(RecipeCategory.MISC, star)
                .requires(Items.GUNPOWDER)
                .requires(ModItems.LITHIUM_SALT)
                .unlockedBy("has_lithium_salt", has(ModItems.LITHIUM_SALT))
                .save(output, id("red_firework_star_from_lithium_salt"));
    }

    /**
     * Adds the vanilla uses of the beach placer minerals: zircon opacifies glaze, monazite makes a brighter lantern.
     *
     * @param output recipe output
     */
    private static void beachPlacerUses(RecipeOutput output) {
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, Items.WHITE_GLAZED_TERRACOTTA, 8)
                .define('T', Items.TERRACOTTA)
                .define('Z', ModItems.ZIRCON)
                .pattern("TTT")
                .pattern("TZT")
                .pattern("TTT")
                .unlockedBy("has_zircon", has(ModItems.ZIRCON))
                .save(output, id("white_glazed_terracotta_from_zircon"));
        ShapedRecipeBuilder.shaped(RecipeCategory.DECORATIONS, Items.LANTERN, 2)
                .define('N', Items.IRON_NUGGET)
                .define('T', Items.TORCH)
                .define('M', ModItems.MONAZITE)
                .pattern("NNN")
                .pattern("NTN")
                .pattern("NMN")
                .unlockedBy("has_monazite", has(ModItems.MONAZITE))
                .save(output, id("lantern_from_monazite"));
    }

    /**
     * Adds the uses of the iron formation finds: rich hematite and lean magnetite to iron, the manganese ores and
     * hematite as pigments, pyrolusite tinting glass.
     *
     * @param output recipe sink
     */
    private static void ironFormationUses(RecipeOutput output) {
        smelt(output, Ingredient.of(ModItems.RAW_HEMATITE), Items.IRON_INGOT, "raw_hematite", ModItems.RAW_HEMATITE);
        smelt(output, Ingredient.of(ModBlocks.HEMATITE_ORE), Items.IRON_INGOT, "hematite_ore", ModBlocks.HEMATITE_ORE);
        nuggets(output, Ingredient.of(ModItems.RAW_MAGNETITE), "raw_magnetite", ModItems.RAW_MAGNETITE);
        nuggets(output, Ingredient.of(ModBlocks.MAGNETITE_ORE), "magnetite_ore", ModBlocks.MAGNETITE_ORE);
        dye(output, ModItems.RAW_HEMATITE, Items.RED_DYE, 1);
        dye(output, ModItems.PYROLUSITE, Items.BLACK_DYE, 1);
        dye(output, ModItems.BRAUNITE, Items.BLACK_DYE, 1);
        ShapedRecipeBuilder.shaped(RecipeCategory.BUILDING_BLOCKS, Items.PURPLE_STAINED_GLASS, 8)
                .define('G', Items.GLASS)
                .define('P', ModItems.PYROLUSITE)
                .pattern("GGG")
                .pattern("GPG")
                .pattern("GGG")
                .unlockedBy("has_pyrolusite", has(ModItems.PYROLUSITE))
                .save(output, id("purple_stained_glass_from_pyrolusite"));
    }

    /**
     * Adds smelting and blasting of a lean iron ore into five iron nuggets, half an ingot.
     *
     * @param output recipe output
     * @param ingredient the ore or raw ore
     * @param name recipe id suffix
     * @param unlock item that unlocks the recipes
     */
    private static void nuggets(RecipeOutput output, Ingredient ingredient, String name, ItemLike unlock) {
        ItemStack result = new ItemStack(Items.IRON_NUGGET, LEAN_NUGGETS);
        SimpleCookingRecipeBuilder.generic(ingredient, RecipeCategory.MISC, result, INGOT_EXPERIENCE, SMELTING_TIME,
                        RecipeSerializer.SMELTING_RECIPE, SmeltingRecipe::new)
                .unlockedBy(getHasName(unlock), has(unlock))
                .save(output, id("iron_nugget_from_smelting_" + name));
        SimpleCookingRecipeBuilder.generic(ingredient, RecipeCategory.MISC, result.copy(), INGOT_EXPERIENCE,
                        BLASTING_TIME, RecipeSerializer.BLASTING_RECIPE, BlastingRecipe::new)
                .unlockedBy(getHasName(unlock), has(unlock))
                .save(output, id("iron_nugget_from_blasting_" + name));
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
    private static RecipeOutput withoutAdvancements(RecipeOutput output) {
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
    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, name);
    }

    /**
     * Names an item tag.
     *
     * @param id tag id such as {@code c:raw_materials/chromite}
     * @return the tag key
     */
    private static TagKey<Item> tag(String id) {
        return TagKey.create(Registries.ITEM, ResourceLocation.parse(id));
    }
}
