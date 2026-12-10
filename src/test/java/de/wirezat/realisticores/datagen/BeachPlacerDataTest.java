package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class BeachPlacerDataTest {
    private static String data(String path) throws IOException {
        try (InputStream in = BeachPlacerDataTest.class.getResourceAsStream("/data/" + path + ".json")) {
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
}
