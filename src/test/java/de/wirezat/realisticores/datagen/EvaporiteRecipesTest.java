package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class EvaporiteRecipesTest {
    private static String data(String path) throws IOException {
        try (InputStream in = EvaporiteRecipesTest.class.getResourceAsStream("/data/" + path + ".json")) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String recipe(String name) throws IOException {
        return data("realisticores/recipe/" + name);
    }

    @Test
    void saltCuresLeather() throws IOException {
        String json = recipe("leather_from_salt");
        assertTrue(json.contains("\"id\": \"minecraft:leather\""), json);
        assertTrue(json.split("minecraft:rotten_flesh", -1).length - 1 == 4, json);
        assertTrue(json.contains("realisticores:salt\""), json);
    }

    @Test
    void gypsumGivesWhiteDyeAndBurnsToAnhydrite() throws IOException {
        String dye = recipe("white_dye_from_gypsum");
        assertTrue(dye.contains("minecraft:white_dye") && dye.contains("\"count\": 2"), dye);
        String burnt = recipe("anhydrite_from_smelting_gypsum");
        assertTrue(burnt.contains("minecraft:smelting") && burnt.contains("realisticores:gypsum"), burnt);
        assertTrue(burnt.contains("\"id\": \"realisticores:anhydrite\""), burnt);
    }

    @Test
    void sylviteGivesBoneMeal() throws IOException {
        String json = recipe("bone_meal_from_sylvite");
        assertTrue(json.contains("minecraft:bone_meal") && json.contains("\"count\": 3"), json);
    }

    @Test
    void blackPowder() throws IOException {
        String json = recipe("gunpowder_from_sulfur_and_nitratine");
        assertTrue(json.contains("\"id\": \"minecraft:gunpowder\"") && json.contains("\"count\": 3"), json);
        assertTrue(json.contains("realisticores:sulfur") && json.contains("realisticores:nitratine"), json);
        assertTrue(json.contains("minecraft:charcoal"), json);
    }

    @Test
    void lithiumSaltColoursAFireworkStarRed() throws IOException {
        String json = recipe("red_firework_star_from_lithium_salt");
        assertTrue(json.contains("minecraft:firework_star") && json.contains("minecraft:gunpowder"), json);
        assertTrue(json.contains("realisticores:lithium_salt") && json.contains("11743532"), json);
    }

    @Test
    void storageBlocksRoundTrip() throws IOException {
        for (String name : new String[] {"salt", "sylvite", "sulfur", "lithium_salt", "nitratine"}) {
            assertTrue(recipe(name + "_block").contains("realisticores:" + name + "\""), name);
            assertTrue(recipe(name + "_from_block").contains("realisticores:" + name + "_block"), name);
        }
    }

    @Test
    void evaporitesAreNotBaseStone() throws IOException {
        String json = data("minecraft/tags/block/base_stone_overworld");
        for (String rock : new String[] {"rock_salt", "anhydrite", "gypsum"}) {
            assertFalse(json.contains("realisticores:" + rock + "\""), rock);
        }
    }
}
