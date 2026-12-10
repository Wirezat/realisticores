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
