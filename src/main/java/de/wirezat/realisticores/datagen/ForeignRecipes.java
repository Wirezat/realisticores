package de.wirezat.realisticores.datagen;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.smelter.Station;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.data.CachedOutput;
import net.minecraft.data.DataProvider;
import net.minecraft.data.PackOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import org.jetbrains.annotations.Nullable;

/** Writes the recipes that turn own fantasy raw items into items of other mods, each loading only with its mod. */
final class ForeignRecipes implements DataProvider {
    private static final String MYTHIC = "mythicmetals";
    private static final String ARCANUS = "forbidden_arcanus";
    private static final String SOULS = "soulsweapons";
    private static final String IRONS = "irons_spellbooks";
    private static final int BLASTING_TIME = 100;
    private static final int MITHRIL_BLASTING_TIME = 200;
    private static final int SMELTER_TIME = 800;
    private static final float EXPERIENCE_PER_NUGGET = 0.1F;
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
        nuggets("raw_orichalcum", "orichalcum_nugget", 4);
        nuggets("raw_adamantite", "adamantite_nugget", 6);
        nuggets("raw_runite", "runite_nugget", 6);
        blasting("raw_unobtainium", MYTHIC, "unobtainium", 1, 0.7F, BLASTING_TIME, loaded(MYTHIC));
        cut("morkite_crystal", MYTHIC, "morkite");
        cut("starrite_crystal", MYTHIC, "starrite");
        cut("arcane_crystal_raw", ARCANUS, "arcane_crystal");
        cut("runic_shard", ARCANUS, "rune");
        cut("stellarite_piece_raw", ARCANUS, "stellarite_piece");
        cut("lunar_shard", SOULS, "moonstone");
        smelter(Station.CRUCIBLE, "raw_truesilver", null, "mythril_nugget", 24);
        smelter(Station.CRUCIBLE, "raw_banglum", null, "banglum_nugget", 16);
        smelter(Station.CRUCIBLE, "raw_prometheum", null, "prometheum_nugget", 16);
        smelter(Station.CRUCIBLE, "raw_carmot", ItemTags.COALS, "carmot_nugget", 16);
        smelter(Station.SHAFT_FURNACE, "raw_aquarium", ItemTags.SAND, "aquarium_nugget", 16);
        smelter(Station.SHAFT_FURNACE, "raw_quadrillum", ItemTags.SAND, "quadrillum_nugget", 16);
        blasting("raw_truesilver", IRONS, "mithril_scrap", 1, MITHRIL_EXPERIENCE, MITHRIL_BLASTING_TIME, loaded(IRONS));
        cook("smelting", "raw_truesilver", IRONS, "mithril_scrap", 1, MITHRIL_EXPERIENCE, 2 * MITHRIL_BLASTING_TIME,
                loaded(IRONS), not(MYTHIC));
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
     * Adds blasting of an own raw item into Mythic Metals nuggets.
     *
     * @param input own item id path
     * @param nugget item id path of the nugget
     * @param count nuggets per raw item
     */
    private void nuggets(String input, String nugget, int count) {
        blasting(input, MYTHIC, nugget, count, EXPERIENCE_PER_NUGGET * count, BLASTING_TIME, loaded(MYTHIC));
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
     * Adds a crucible or shaft furnace recipe of an own raw item into Mythic Metals nuggets, with slag from the shaft
     * furnace.
     *
     * @param station furnace the recipe runs in
     * @param input own item id path, four per run
     * @param secondary tag of the second input, or null if the recipe needs none
     * @param nugget item id path of the nugget
     * @param count nuggets per run
     */
    private void smelter(Station station, String input, @Nullable TagKey<Item> secondary, String nugget, int count) {
        JsonObject recipe = new JsonObject();
        recipe.addProperty("type", RealisticOres.MOD_ID + ":smelter");
        recipe.addProperty("station", station.getSerializedName());
        JsonObject primary = item(input);
        primary.addProperty("count", 4);
        recipe.add("primary", primary);
        if (secondary != null) {
            JsonObject tag = new JsonObject();
            tag.addProperty("tag", secondary.location().toString());
            tag.addProperty("count", 1);
            recipe.add("secondary", tag);
        }
        recipe.add("result", stack(MYTHIC, nugget, count));
        if (station == Station.SHAFT_FURNACE) {
            recipe.add("byproduct", stack(RealisticOres.MOD_ID, "slag", 1));
        }
        recipe.addProperty("time", SMELTER_TIME);
        save(recipe, station.getSerializedName() + "/" + input, loaded(MYTHIC));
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
