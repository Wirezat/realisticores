package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class PorphyryRecipesTest {
    /**
     * Reads a generated recipe of the mod.
     *
     * @param name recipe id without namespace
     * @return the recipe JSON as text
     */
    private static String recipe(String name) throws IOException {
        try (InputStream in = PorphyryRecipesTest.class
                .getResourceAsStream("/data/realisticores/recipe/" + name + ".json")) {
            assertNotNull(in, name);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void anvilFromMolybdenite() throws IOException {
        String json = recipe("anvil_from_molybdenite");
        assertTrue(json.contains("\"minecraft:anvil\""), json);
        assertTrue(json.contains("\"IMI\""), json);
        assertTrue(json.contains("minecraft:iron_block"), json);
        assertTrue(json.contains("realisticores:molybdenite"), json);
    }

    @Test
    void heavyPressurePlateFromTourmaline() throws IOException {
        String json = recipe("heavy_weighted_pressure_plate_from_tourmaline");
        assertTrue(json.contains("\"minecraft:heavy_weighted_pressure_plate\""), json);
        assertTrue(json.contains("minecraft:stone_pressure_plate"), json);
        assertTrue(json.contains("realisticores:tourmaline"), json);
    }
}
