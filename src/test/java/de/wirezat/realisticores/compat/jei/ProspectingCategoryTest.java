package de.wirezat.realisticores.compat.jei;

import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.wirezat.realisticores.ore.Deposit;
import de.wirezat.realisticores.ore.DepositRegistry;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class ProspectingCategoryTest {
    @Test
    void everyTrailHasAText() throws IOException {
        for (String language : List.of("en_us", "de_de")) {
            try (Reader reader = new InputStreamReader(ProspectingCategoryTest.class.getResourceAsStream(
                    "/assets/realisticores/lang/" + language + ".json"), StandardCharsets.UTF_8)) {
                JsonObject lang = JsonParser.parseReader(reader).getAsJsonObject();
                List<String> missing = DepositRegistry.load().deposits().values().stream()
                        .filter(deposit -> !deposit.indicators().isEmpty()).map(Deposit::id)
                        .filter(id -> !lang.has("jei.realisticores.prospecting." + id)).sorted().toList();
                assertTrue(missing.isEmpty(), language + " " + missing);
            }
        }
    }
}
