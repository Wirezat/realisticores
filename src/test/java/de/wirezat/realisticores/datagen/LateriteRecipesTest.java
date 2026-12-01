package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class LateriteRecipesTest {
    private static String data(String path) throws IOException {
        try (InputStream in = LateriteRecipesTest.class.getResourceAsStream("/data/" + path + ".json")) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String recipe(String name) throws IOException {
        return data("realisticores/recipe/" + name);
    }

    @Test
    void limoniteOresSmeltToIron() throws IOException {
        for (String way : new String[] {"smelting", "blasting"}) {
            String raw = recipe("iron_ingot_from_" + way + "_raw_nickel_limonite");
            assertTrue(raw.contains("realisticores:raw_nickel_limonite") && raw.contains("minecraft:iron_ingot"), raw);
            String ores = recipe("iron_ingot_from_" + way + "_laterite_ore");
            assertTrue(ores.contains("realisticores:laterite_iron_ore"), ores);
            assertTrue(ores.contains("realisticores:nickel_limonite_ore"), ores);
            assertTrue(ores.contains("minecraft:iron_ingot"), ores);
        }
    }

    @Test
    void bauxiteLinesTheBlastFurnace() throws IOException {
        String json = recipe("blast_furnace_from_bauxite");
        assertTrue(json.contains("\"id\": \"minecraft:blast_furnace\""), json);
        assertTrue(json.contains("realisticores:bauxite"), json);
        assertTrue(json.contains("minecraft:furnace"), json);
        assertTrue(json.contains("c:ingots/iron"), json);
        assertTrue(json.contains("\"BBB\""), json);
    }

    @Test
    void nickelLimoniteMakesAShield() throws IOException {
        String json = recipe("shield_from_raw_nickel_limonite");
        assertTrue(json.contains("\"id\": \"minecraft:shield\""), json);
        assertTrue(json.contains("realisticores:raw_nickel_limonite"), json);
        assertTrue(json.contains("minecraft:planks"), json);
    }

    @Test
    void garnieriteGivesTwoGreenDye() throws IOException {
        String json = recipe("green_dye_from_garnierite");
        assertTrue(json.contains("minecraft:green_dye") && json.contains("\"count\": 2"), json);
    }

    @Test
    void asbolaneGivesBlueDyeAndCobaltGlass() throws IOException {
        assertTrue(recipe("blue_dye_from_asbolane").contains("minecraft:blue_dye"));
        String glass = recipe("blue_stained_glass_from_asbolane");
        assertTrue(glass.contains("minecraft:blue_stained_glass") && glass.contains("\"count\": 8"), glass);
        assertTrue(glass.contains("realisticores:asbolane") && glass.contains("minecraft:glass"), glass);
    }

    @Test
    void massifRocksCountAsBaseStone() throws IOException {
        String json = data("minecraft/tags/block/base_stone_overworld");
        assertTrue(json.contains("realisticores:serpentinite"), json);
        assertTrue(json.contains("realisticores:peridotite"), json);
    }
}
