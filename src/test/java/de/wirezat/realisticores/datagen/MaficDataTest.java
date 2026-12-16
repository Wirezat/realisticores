package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class MaficDataTest {
    private static String data(String path) throws IOException {
        try (InputStream in = MaficDataTest.class.getResourceAsStream("/data/" + path + ".json")) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void magnetititeHoldsBackOnlyVanadium() throws IOException {
        assertTrue(data("c/tags/block/ores/vanadium").contains("realisticores:magnetitite"));
        assertFalse(data("c/tags/block/ores/iron").contains("realisticores:magnetitite"));
    }

    @Test
    void gabbroAndNoriteAreBaseStone() throws IOException {
        String json = data("minecraft/tags/block/base_stone_overworld");
        assertTrue(json.contains("realisticores:gabbro"), json);
        assertTrue(json.contains("realisticores:norite"), json);
    }

    @Test
    void titanomagnetiteSmeltsToFiveNuggets() throws IOException {
        String json = data("realisticores/recipe/iron_nugget_from_smelting_titanomagnetite");
        assertTrue(json.contains("realisticores:titanomagnetite") && json.contains("minecraft:iron_nugget"), json);
        assertTrue(json.contains("\"count\": 5"), json);
    }
}
