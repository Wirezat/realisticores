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
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PanRecipesTest {
    private static JsonObject recipe(String name) throws IOException, URISyntaxException {
        URL url = PanRecipesTest.class.getResource("/data/realisticores/recipe/" + name + ".json");
        assertNotNull(url, name);
        return JsonParser.parseString(Files.readString(Path.of(url.toURI()))).getAsJsonObject();
    }

    @ParameterizedTest
    @CsvSource({"iron_pan, c:ingots/iron"})
    void panTakesThreeMaterialsAndAStick(String pan, String material) throws IOException, URISyntaxException {
        JsonObject recipe = recipe(pan);
        assertEquals("[\"  S\",\"M M\",\" M \"]", recipe.get("pattern").toString());
        assertEquals(material, recipe.getAsJsonObject("key").getAsJsonObject("M").get("tag").getAsString());
        assertEquals("c:rods/wooden", recipe.getAsJsonObject("key").getAsJsonObject("S").get("tag").getAsString());
    }
}
