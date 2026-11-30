package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class KimberliteRecipesTest {
    @Test
    void grindstoneFromPyrope() throws IOException {
        try (InputStream in = KimberliteRecipesTest.class
                .getResourceAsStream("/data/realisticores/recipe/grindstone_from_pyrope.json")) {
            assertNotNull(in);
            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(json.contains("\"minecraft:grindstone\""), json);
            assertTrue(json.contains("realisticores:pyrope"), json);
        }
    }
}
