package de.wirezat.realisticores.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.wirezat.realisticores.RealisticOres;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;

/** Writes the recipes that turn own fantasy raw items into items of other mods, each loading only with its mod. */
final class ForeignRecipes implements DataProvider {
    private static final String MYTHIC = "mythicmetals";
    private static final String ARCANUS = "forbidden_arcanus";
    private static final String SOULS = "soulsweapons";
    private static final String IRONS = "irons_spellbooks";
    private static final int SMELTING_TIME = 200;
    private static final int BLASTING_TIME = 100;
    private static final int MITHRIL_BLASTING_TIME = 200;
    private static final float DEFAULT_EXPERIENCE = 1.0F;
    private static final float MITHRIL_EXPERIENCE = 40.0F;

    private final PackOutput.PathProvider recipes;
    private final List<CompletableFuture<?>> writes = new ArrayList<>();
    private CachedOutput cache;

    /**
     * Creates the provider.
     *
     * @param output target pack
     */
    ForeignRecipes(PackOutput output) {
        this.recipes = output.createPathProvider(PackOutput.Target.DATA_PACK, "recipe");
    }

    @Override
    public CompletableFuture<?> run(CachedOutput output) {
        cache = output;
        writes.clear();
        both("raw_carmot", MYTHIC, "carmot_ingot", 1.2F);
        for (String metal : List.of("quadrillum", "aquarium", "banglum", "prometheum")) {
            both("raw_" + metal, MYTHIC, metal + "_ingot", 0.7F);
        }
        blasting("raw_orichalcum", MYTHIC, "orichalcum_ingot", 1.5F, BLASTING_TIME, loaded(MYTHIC));
        blasting("raw_adamantite", MYTHIC, "adamantite_ingot", 1.5F, BLASTING_TIME, loaded(MYTHIC));
        blasting("raw_runite", MYTHIC, "runite_ingot", 1.0F, BLASTING_TIME, loaded(MYTHIC));
        blasting("starrite_crystal", MYTHIC, "starrite", 0.7F, BLASTING_TIME, loaded(MYTHIC));
        blasting("raw_unobtainium", MYTHIC, "unobtainium", 0.7F, BLASTING_TIME, loaded(MYTHIC));
        both("morkite_crystal", MYTHIC, "morkite", DEFAULT_EXPERIENCE);
        both("stellarite_piece_raw", ARCANUS, "stellarite_piece", DEFAULT_EXPERIENCE);
        both("arcane_crystal_raw", ARCANUS, "arcane_crystal", DEFAULT_EXPERIENCE);
        both("runic_shard", ARCANUS, "rune", DEFAULT_EXPERIENCE);
        both("lunar_shard", SOULS, "moonstone", DEFAULT_EXPERIENCE);
        cook("smelting", "raw_truesilver", MYTHIC, "mythril_ingot", 1.5F, SMELTING_TIME, loaded(MYTHIC));
        blasting("raw_truesilver", MYTHIC, "mythril_ingot", 1.5F, BLASTING_TIME, loaded(MYTHIC), not(IRONS));
        blasting("raw_truesilver", IRONS, "mithril_scrap", MITHRIL_EXPERIENCE, MITHRIL_BLASTING_TIME, loaded(IRONS));
        cook("smelting", "raw_truesilver", IRONS, "mithril_scrap", MITHRIL_EXPERIENCE, 2 * MITHRIL_BLASTING_TIME,
                loaded(IRONS), not(MYTHIC));
        JsonObject verglas = new JsonObject();
        verglas.addProperty("type", "minecraft:crafting_shapeless");
        verglas.addProperty("category", "misc");
        JsonArray ingredients = new JsonArray();
        ingredients.add(item("verglas_shard"));
        verglas.add("ingredients", ingredients);
        save(verglas, "crafting", "verglas_shard", SOULS, "verglas", loaded(SOULS));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Foreign recipes";
    }

    /**
     * Adds smelting and blasting of an own item into a mod's item, blasting at half the time.
     *
     * @param input own item id path
     * @param mod id of the mod the result belongs to
     * @param result item id path of the result in that mod
     * @param experience experience per item
     */
    private void both(String input, String mod, String result, float experience) {
        cook("smelting", input, mod, result, experience, SMELTING_TIME, loaded(mod));
        blasting(input, mod, result, experience, BLASTING_TIME, loaded(mod));
    }

    /**
     * Adds blasting of an own item into a mod's item.
     *
     * @param input own item id path
     * @param mod id of the mod the result belongs to
     * @param result item id path of the result in that mod
     * @param experience experience per item
     * @param time cooking time in ticks
     * @param conditions load conditions of the recipe
     */
    private void blasting(String input, String mod, String result, float experience, int time,
            JsonObject... conditions) {
        cook("blasting", input, mod, result, experience, time, conditions);
    }

    /**
     * Adds a cooking recipe of an own item into a mod's item.
     *
     * @param device {@code smelting} or {@code blasting}
     * @param input own item id path
     * @param mod id of the mod the result belongs to
     * @param result item id path of the result in that mod
     * @param experience experience per item
     * @param time cooking time in ticks
     * @param conditions load conditions of the recipe
     */
    private void cook(String device, String input, String mod, String result, float experience, int time,
            JsonObject... conditions) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:" + device);
        recipe.addProperty("category", "misc");
        recipe.addProperty("cookingtime", time);
        recipe.addProperty("experience", experience);
        recipe.add("ingredient", item(input));
        save(recipe, device, input, mod, result, conditions);
    }

    /**
     * Completes a recipe with its result and conditions and queues it for writing.
     *
     * @param recipe the recipe without result
     * @param device recipe kind used in the id
     * @param input own item id path
     * @param mod id of the mod the result belongs to
     * @param result item id path of the result in that mod
     * @param conditions load conditions of the recipe
     */
    private void save(JsonObject recipe, String device, String input, String mod, String result,
            JsonObject... conditions) {
        JsonObject stack = new JsonObject();
        stack.addProperty("id", mod + ":" + result);
        stack.addProperty("count", 1);
        recipe.add("result", stack);
        JsonArray list = new JsonArray();
        for (JsonObject condition : conditions) {
            list.add(condition);
        }
        recipe.add("neoforge:conditions", list);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID,
                result + "_from_" + device + "_" + input);
        writes.add(DataProvider.saveStable(cache, recipe, recipes.json(id)));
    }

    /**
     * Names an own item as an ingredient.
     *
     * @param path item id path
     * @return the ingredient json
     */
    private static JsonObject item(String path) {
        JsonObject item = new JsonObject();
        item.addProperty("item", RealisticOres.MOD_ID + ":" + path);
        return item;
    }

    /**
     * Builds a condition that a mod is loaded.
     *
     * @param mod mod id
     * @return the condition json
     */
    private static JsonObject loaded(String mod) {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "neoforge:mod_loaded");
        condition.addProperty("modid", mod);
        return condition;
    }

    /**
     * Builds a condition that a mod is not loaded.
     *
     * @param mod mod id
     * @return the condition json
     */
    private static JsonObject not(String mod) {
        JsonObject condition = new JsonObject();
        condition.addProperty("type", "neoforge:not");
        condition.add("value", loaded(mod));
        return condition;
    }
}
