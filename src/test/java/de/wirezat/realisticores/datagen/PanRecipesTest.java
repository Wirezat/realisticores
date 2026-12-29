package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PanRecipesTest {
    private static JsonObject recipe(String name) throws IOException, URISyntaxException {
        URL url = PanRecipesTest.class.getResource("/data/realisticores/recipe/" + name + ".json");
        assertNotNull(url, name);
        return JsonParser.parseString(Files.readString(Path.of(url.toURI()))).getAsJsonObject();
    }

    @ParameterizedTest
    @CsvSource({"wooden_pan, minecraft:planks", "stone_pan, minecraft:stone_tool_materials",
        "bronze_pan, c:ingots/bronze", "iron_pan, c:ingots/iron", "steel_pan, c:ingots/steel",
        "golden_pan, c:ingots/gold", "diamond_pan, c:gems/diamond"})
    void panTakesThreeMaterialsAndAStick(String pan, String material) throws IOException, URISyntaxException {
        JsonObject recipe = recipe(pan);
        assertEquals("[\"  S\",\"M M\",\" M \"]", recipe.get("pattern").toString());
        assertEquals(material, recipe.getAsJsonObject("key").getAsJsonObject("M").get("tag").getAsString());
        assertEquals("c:rods/wooden", recipe.getAsJsonObject("key").getAsJsonObject("S").get("tag").getAsString());
    }

    @Test
    void netheritePanIsSmithedFromTheDiamondPan() throws IOException, URISyntaxException {
        JsonObject recipe = recipe("netherite_pan_smithing");
        assertEquals("minecraft:smithing_transform", recipe.get("type").getAsString());
        assertEquals("realisticores:diamond_pan", recipe.getAsJsonObject("base").get("item").getAsString());
        assertEquals("minecraft:netherite_upgrade_smithing_template",
                recipe.getAsJsonObject("template").get("item").getAsString());
        assertEquals("c:ingots/netherite", recipe.getAsJsonObject("addition").get("tag").getAsString());
        assertEquals("realisticores:netherite_pan", recipe.getAsJsonObject("result").get("id").getAsString());
    }
}
