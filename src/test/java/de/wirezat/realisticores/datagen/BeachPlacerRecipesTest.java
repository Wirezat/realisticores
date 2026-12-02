package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class BeachPlacerRecipesTest {
    private static String data(String path) throws IOException {
        try (InputStream in = BeachPlacerRecipesTest.class.getResourceAsStream("/data/" + path + ".json")) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void heavyMineralSandHasNoOreTag() throws IOException {
        assertFalse(data("c/tags/block/ores").contains("heavy_mineral_sand"));
        assertFalse(data("c/tags/item/ores").contains("heavy_mineral_sand"));
    }

    @Test
    void heavyMineralSandDropsSandWithoutSilkTouch() throws IOException {
        String json = data("realisticores/loot_table/blocks/heavy_mineral_sand");
        assertTrue(json.contains("minecraft:silk_touch") && json.contains("\"name\": \"minecraft:sand\""), json);
    }

    @Test
    void zirconGlazesTerracottaWhite() throws IOException {
        String json = data("realisticores/recipe/white_glazed_terracotta_from_zircon");
        assertTrue(json.contains("\"id\": \"minecraft:white_glazed_terracotta\"") && json.contains("\"count\": 8"),
                json);
        assertTrue(json.contains("realisticores:zircon") && json.contains("minecraft:terracotta\""), json);
    }

    @Test
    void monaziteMakesTwoLanterns() throws IOException {
        String json = data("realisticores/recipe/lantern_from_monazite");
        assertTrue(json.contains("\"id\": \"minecraft:lantern\"") && json.contains("\"count\": 2"), json);
        assertTrue(json.contains("realisticores:monazite") && json.contains("minecraft:torch"), json);
    }
}
