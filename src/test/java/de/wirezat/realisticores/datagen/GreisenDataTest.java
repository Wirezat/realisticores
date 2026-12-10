package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class GreisenDataTest {
    private static String data(String path) throws IOException {
        try (InputStream in = GreisenDataTest.class
                .getResourceAsStream("/data/realisticores/" + path + ".json")) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void marbleLapisDropsLikeVanillaLapis() throws IOException {
        String json = data("loot_table/blocks/marble_lapis_ore");
        assertTrue(json.contains("\"min\": 4.0") && json.contains("\"max\": 9.0"), json);
        assertTrue(json.contains("minecraft:lapis_lazuli"), json);
    }
}
