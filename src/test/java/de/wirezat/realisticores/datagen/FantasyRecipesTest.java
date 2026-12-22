package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class FantasyRecipesTest {
    private static final String MYTHIC = "mythicmetals";
    private static final String ARCANUS = "forbidden_arcanus";
    private static final String SOULS = "soulsweapons";
    private static final String IRONS = "irons_spellbooks";
    private static final List<String> BOTH = List.of("smelting", "blasting");
    private static final List<String> BLAST = List.of("blasting");

    /**
     * A way from an own raw item to a mod's item.
     *
     * @param input own item id path
     * @param result full id of the mod's item
     * @param devices recipe kinds that take this way
     */
    private record Way(String input, String result, List<String> devices) {
    }

    private static final List<Way> WAYS = List.of(
            new Way("raw_orichalcum", MYTHIC + ":orichalcum_ingot", BLAST),
            new Way("raw_adamantite", MYTHIC + ":adamantite_ingot", BLAST),
            new Way("raw_runite", MYTHIC + ":runite_ingot", BLAST),
            new Way("raw_carmot", MYTHIC + ":carmot_ingot", BOTH),
            new Way("raw_quadrillum", MYTHIC + ":quadrillum_ingot", BOTH),
            new Way("raw_aquarium", MYTHIC + ":aquarium_ingot", BOTH),
            new Way("raw_banglum", MYTHIC + ":banglum_ingot", BOTH),
            new Way("raw_prometheum", MYTHIC + ":prometheum_ingot", BOTH),
            new Way("starrite_crystal", MYTHIC + ":starrite", BLAST),
            new Way("raw_unobtainium", MYTHIC + ":unobtainium", BLAST),
            new Way("morkite_crystal", MYTHIC + ":morkite", BOTH),
            new Way("stellarite_piece_raw", ARCANUS + ":stellarite_piece", BOTH),
            new Way("arcane_crystal_raw", ARCANUS + ":arcane_crystal", BOTH),
            new Way("runic_shard", ARCANUS + ":rune", BOTH),
            new Way("lunar_shard", SOULS + ":moonstone", BOTH),
            new Way("verglas_shard", SOULS + ":verglas", List.of("crafting")),
            new Way("raw_truesilver", MYTHIC + ":mythril_ingot", BOTH),
            new Way("raw_truesilver", IRONS + ":mithril_scrap", BOTH));

    /**
     * Reads a generated recipe of the mod.
     *
     * @param name recipe path
     * @return the parsed recipe json
     */
    private static JsonObject recipe(String name) throws IOException {
        try (InputStream in = FantasyRecipesTest.class.getResourceAsStream(
                "/data/realisticores/recipe/" + name + ".json")) {
            assertNotNull(in, name);
            return JsonParser.parseString(new String(in.readAllBytes(), StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    /**
     * Names the recipe of a way on a device.
     *
     * @param way the way
     * @param device smelting, blasting or crafting
     * @return the recipe path
     */
    private static String id(Way way, String device) {
        String result = way.result().substring(way.result().indexOf(':') + 1);
        return result + "_from_" + device + "_" + way.input();
    }

    /**
     * Lists the mods named by the recipe's top-level conditions, a leading {@code !} marking a negated one.
     *
     * @param json the recipe
     * @return mod ids, negated ones prefixed with {@code !}
     */
    private static List<String> mods(JsonObject json) {
        List<String> mods = new ArrayList<>();
        assertTrue(json.has("neoforge:conditions"), json.toString());
        for (JsonElement element : json.getAsJsonArray("neoforge:conditions")) {
            JsonObject condition = element.getAsJsonObject();
            boolean not = condition.get("type").getAsString().equals("neoforge:not");
            JsonObject loaded = not ? condition.getAsJsonObject("value") : condition;
            assertEquals("neoforge:mod_loaded", loaded.get("type").getAsString(), json.toString());
            mods.add((not ? "!" : "") + loaded.get("modid").getAsString());
        }
        return mods;
    }

    @Test
    void everyFantasyRawItemHasAWay() throws IOException {
        for (Way way : WAYS) {
            for (String device : way.devices()) {
                String json = recipe(id(way, device)).toString();
                assertTrue(json.contains("realisticores:" + way.input()), json);
                assertTrue(json.contains(way.result()), json);
                assertTrue(json.contains("minecraft:" + device) || device.equals("crafting"), json);
            }
        }
    }

    @Test
    void everyWayNamesItsMod() throws IOException {
        for (Way way : WAYS) {
            for (String device : way.devices()) {
                String mod = way.result().substring(0, way.result().indexOf(':'));
                assertTrue(mods(recipe(id(way, device))).contains(mod), id(way, device));
            }
        }
    }

    @Test
    void truesilverSplitsByDevice() throws IOException {
        assertEquals(List.of(MYTHIC), mods(recipe("mythril_ingot_from_smelting_raw_truesilver")));
        assertEquals(List.of(IRONS), mods(recipe("mithril_scrap_from_blasting_raw_truesilver")));
        assertEquals(List.of(IRONS, "!" + MYTHIC), mods(recipe("mithril_scrap_from_smelting_raw_truesilver")));
        assertEquals(List.of(MYTHIC, "!" + IRONS), mods(recipe("mythril_ingot_from_blasting_raw_truesilver")));
    }
}
