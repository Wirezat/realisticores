package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.metal.Metal;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class MetalConversionTest {
    private static String data(String path) throws IOException {
        try (InputStream in = MetalConversionTest.class.getResourceAsStream("/data/" + path + ".json")) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static String recipe(String name) throws IOException {
        return data("realisticores/recipe/" + name);
    }

    @ParameterizedTest
    @EnumSource(Metal.class)
    void metalConvertsBetweenNuggetIngotAndBlock(Metal metal) throws IOException {
        String block = metal.id() + "_block";
        assertTrue(recipe(metal.ingotId() + "_from_nuggets").contains("realisticores:" + metal.nuggetId()));
        assertTrue(recipe(block).contains("realisticores:" + metal.ingotId()));
        assertTrue(recipe(metal.ingotId() + "_from_block").contains("\"count\": 9"));
        assertTrue(recipe(metal.nuggetId()).contains("\"count\": 9"));
    }

    @Test
    void copperConvertsBetweenNuggetAndIngot() throws IOException {
        assertTrue(recipe("copper_ingot_from_nuggets").contains("minecraft:copper_ingot"));
        assertTrue(recipe("copper_nugget").contains("\"count\": 9"));
    }

    @Test
    void slagHasTheCommonTag() throws IOException {
        assertTrue(data("c/tags/item/slag").contains("realisticores:slag"));
    }
}
