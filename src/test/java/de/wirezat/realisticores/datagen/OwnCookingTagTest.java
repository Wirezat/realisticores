package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStreamReader;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class OwnCookingTagTest {
    @ParameterizedTest
    @CsvSource({"cassiterite, true", "raw_truesilver, true", "vein_quartz_galena_ore, true",
            "anthracite, false", "lignite, false", "slag, false", "lead_nugget, false"})
    void tagHoldsOresAndRawMaterials(String item, boolean listed) throws IOException {
        try (var tag = getClass().getResourceAsStream("/data/realisticores/tags/item/own_cooking_only.json")) {
            assertNotNull(tag);
            assertEquals(listed, JsonParser.parseReader(new InputStreamReader(tag)).toString()
                    .contains("\"realisticores:" + item + "\""));
        }
    }
}
