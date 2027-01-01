package de.wirezat.realisticores.client.machine;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class StarVoiceTest {
    private static JsonObject read(String file) throws IOException {
        try (InputStream in = StarVoiceTest.class.getResourceAsStream("/assets/realisticores/" + file)) {
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @Test
    void everySoundHasItsFilesAndSubtitles() throws IOException {
        JsonObject sounds = read("sounds.json");
        List<String> entries = new ArrayList<>(List.of(StarVoice.CRACKLE));
        for (StarVoice.Role role : StarVoice.Role.values()) {
            entries.add(role.entry());
        }
        for (String entry : entries) {
            assertTrue(sounds.has(entry), entry);
            JsonObject sound = sounds.getAsJsonObject(entry);
            assertFalse(sound.getAsJsonArray("sounds").isEmpty(), entry);
            for (JsonElement file : sound.getAsJsonArray("sounds")) {
                assertTrue(file.isJsonPrimitive(), entry);
            }
            String subtitle = "subtitles.realisticores." + entry;
            assertTrue(subtitle.equals(sound.get("subtitle").getAsString()), entry);
            assertTrue(read("lang/en_us.json").has(subtitle), entry);
            assertTrue(read("lang/de_de.json").has(subtitle), entry);
        }
    }
}
