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

    @Test
    void massifRocksCountAsBaseStone() throws IOException {
        String json = data("minecraft/tags/block/base_stone_overworld");
        assertTrue(json.contains("realisticores:serpentinite"), json);
        assertTrue(json.contains("realisticores:peridotite"), json);
    }
}
