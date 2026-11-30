package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class VeinRecipesTest {
    private static String data(String path) throws IOException {
        try (InputStream in = VeinRecipesTest.class.getResourceAsStream("/data/realisticores/" + path + ".json")) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void veinMineralsGiveDyes() throws IOException {
        assertTrue(data("recipe/black_dye_from_stibnite").contains("minecraft:black_dye"));
        assertTrue(data("recipe/gray_dye_from_galena").contains("minecraft:gray_dye"));
    }

    @Test
    void veinQuartzCutsToQuartzBlock() throws IOException {
        String json = data("recipe/quartz_block_from_vein_quartz_stonecutting");
        assertTrue(json.contains("minecraft:stonecutting"), json);
        assertTrue(json.contains("realisticores:vein_quartz"), json);
        assertTrue(json.contains("minecraft:quartz_block"), json);
    }

    @Test
    void cinnabarOresDropRedstone() throws IOException {
        for (String ore : new String[] {"vein_quartz_cinnabar_ore", "sinter_cinnabar_ore",
                "bleached_andesite_cinnabar_ore"}) {
            String json = data("loot_table/blocks/" + ore);
            assertTrue(json.contains("minecraft:redstone\""), json);
            assertTrue(json.contains("\"min\": 4.0") && json.contains("\"max\": 5.0"), json);
            assertTrue(json.contains("minecraft:fortune") && json.contains("minecraft:silk_touch"), json);
        }
    }

    @Test
    void rawSilverIsATrimMaterial() throws IOException {
        assertTrue(data("trim_material/silver").contains("realisticores:raw_silver"));
    }
}
