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

/** Writes the recipes that turn own fantasy items into items of other mods, each loading only with its mod. */
final class ForeignRecipes implements DataProvider {
    private static final String MYTHIC = "mythicmetals";
    private static final String ARCANUS = "forbidden_arcanus";
    private static final String SOULS = "soulsweapons";
    private static final String IRONS = "irons_spellbooks";
    private static final int MITHRIL_BLASTING_TIME = 200;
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
        cut("morkite_crystal", MYTHIC, "morkite");
        cut("starrite_crystal", MYTHIC, "starrite");
        cut("arcane_crystal_raw", ARCANUS, "arcane_crystal");
        cut("runic_shard", ARCANUS, "rune");
        cut("stellarite_piece_raw", ARCANUS, "stellarite_piece");
        cut("lunar_shard", SOULS, "moonstone");
        blasting("raw_truesilver", IRONS, "mithril_scrap", 1, MITHRIL_EXPERIENCE, MITHRIL_BLASTING_TIME, loaded(IRONS));
        cook("smelting", "raw_truesilver", IRONS, "mithril_scrap", 1, MITHRIL_EXPERIENCE, 2 * MITHRIL_BLASTING_TIME,
                loaded(IRONS), not(MYTHIC));
        JsonObject durasteel = new JsonObject();
        durasteel.addProperty("type", "realisticores:smelter");
        durasteel.addProperty("station", "phlegethon_forge");
        JsonObject quadrillum = new JsonObject();
        quadrillum.addProperty("tag", "c:ingots/quadrillum");
        quadrillum.addProperty("count", 1);
        durasteel.add("primary", quadrillum);
        JsonObject manganese = item("manganese_flakes");
        manganese.addProperty("count", 1);
        durasteel.add("secondary", manganese);
        durasteel.add("result", stack(MYTHIC, "durasteel_ingot", 2));
        durasteel.addProperty("time", 200);
        save(durasteel, "phlegethon_forge/quadrillum_ingot", loaded(MYTHIC));
        JsonObject verglas = new JsonObject();
        verglas.addProperty("type", "minecraft:crafting_shapeless");
        verglas.addProperty("category", "misc");
        JsonArray ingredients = new JsonArray();
        ingredients.add(item("verglas_shard"));
        verglas.add("ingredients", ingredients);
        verglas.add("result", stack(SOULS, "verglas", 1));
        save(verglas, "verglas_from_crafting_verglas_shard", loaded(SOULS));
        return CompletableFuture.allOf(writes.toArray(CompletableFuture[]::new));
    }

    @Override
    public String getName() {
        return "Foreign recipes";
    }

    /**
     * Adds blasting of an own item into a mod's item.
     *
     * @param input own item id path
     * @param mod id of the mod the result belongs to
     * @param result item id path of the result in that mod
     * @param count results per item
     * @param experience experience per item
     * @param time cooking time in ticks
     * @param conditions load conditions of the recipe
     */
    private void blasting(String input, String mod, String result, int count, float experience, int time,
            JsonObject... conditions) {
        cook("blasting", input, mod, result, count, experience, time, conditions);
    }

    /**
     * Adds a cooking recipe of an own item into a mod's item.
     *
     * @param device {@code smelting} or {@code blasting}
     * @param input own item id path
     * @param mod id of the mod the result belongs to
     * @param result item id path of the result in that mod
     * @param count results per item
     * @param experience experience per item
     * @param time cooking time in ticks
     * @param conditions load conditions of the recipe
     */
    private void cook(String device, String input, String mod, String result, int count, float experience, int time,
            JsonObject... conditions) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:" + device);
        recipe.addProperty("category", "misc");
        recipe.addProperty("cookingtime", time);
        recipe.addProperty("experience", experience);
        recipe.add("ingredient", item(input));
        recipe.add("result", stack(mod, result, count));
        save(recipe, result + "_from_" + device + "_" + input, conditions);
    }

    /**
     * Adds cutting of an own crystal into a mod's gem on the stonecutter.
     *
     * @param input own item id path
     * @param mod id of the mod the result belongs to
     * @param result item id path of the result in that mod
     */
    private void cut(String input, String mod, String result) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", "minecraft:stonecutting");
        recipe.add("ingredient", item(input));
        recipe.add("result", stack(mod, result, 1));
        save(recipe, result + "_from_stonecutting_" + input, loaded(mod));
    }

    /**
     * Completes a recipe with its conditions and queues it for writing.
     *
     * @param recipe the recipe without conditions
     * @param name recipe id path
     * @param conditions load conditions of the recipe
     */
    private void save(JsonObject recipe, String name, JsonObject... conditions) {
        JsonArray list = new JsonArray();
        for (JsonObject condition : conditions) {
            list.add(condition);
        }
        recipe.add("neoforge:conditions", list);
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, name);
        writes.add(DataProvider.saveStable(cache, recipe, recipes.json(id)));
    }

    /**
     * Names a result stack.
     *
     * @param mod namespace of the item
     * @param path item id path
     * @param count items in the stack
     * @return the stack json
     */
    private static JsonObject stack(String mod, String path, int count) {
        JsonObject stack = new JsonObject();
        stack.addProperty("id", mod + ":" + path);
        stack.addProperty("count", count);
        return stack;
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
