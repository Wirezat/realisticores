package de.wirezat.realisticores.survey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.wirezat.realisticores.bogiron.BogIronDeposit;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.Deposits;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import org.junit.jupiter.api.Test;

class SurveyMapsTest {
    @Test
    void everyDepositButBogIronHasAMap() {
        assertEquals(Deposits.ALL.stream().map(DepositType::id).filter(id -> !id.equals(BogIronDeposit.ID)).sorted()
                .toList(), SurveyMaps.ALL.stream().map(SurveyMaps.Entry::depositId).sorted().toList());
    }

    @Test
    void everyMapHasItsTexts() throws IOException {
        for (String language : List.of("en_us", "de_de")) {
            try (InputStreamReader reader = new InputStreamReader(SurveyMapsTest.class.getResourceAsStream(
                    "/assets/realisticores/lang/" + language + ".json"), StandardCharsets.UTF_8)) {
                JsonObject lang = JsonParser.parseReader(reader).getAsJsonObject();
                for (SurveyMaps.Entry entry : SurveyMaps.ALL) {
                    String key = entry.item().get().getDescriptionId();
                    assertTrue(lang.has(key) && lang.has(key + ".filled"), language + " " + key);
                    assertTrue(!entry.item().get().ring() || lang.has(key + ".sign"), language + " " + key);
                }
            }
        }
    }
}
