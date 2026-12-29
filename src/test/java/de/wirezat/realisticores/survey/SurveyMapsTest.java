package de.wirezat.realisticores.survey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.bogiron.BogIronDeposit;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.Deposits;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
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
                    assertTrue(lang.has(key) && lang.has(key + ".filled")
                            && lang.has("jei.realisticores." + entry.item().getId().getPath()), language + " " + key);
                    assertTrue(!entry.item().get().ring() || lang.has(key + ".sign"), language + " " + key);
                }
            }
        }
    }

    @Test
    void chestsHoldEveryMapOnce() throws IOException {
        try (InputStreamReader reader = new InputStreamReader(SurveyMapsTest.class.getResourceAsStream(
                "/data/realisticores/loot_table/inject/survey_maps.json"), StandardCharsets.UTF_8)) {
            JsonObject pool = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonArray("pools").get(0)
                    .getAsJsonObject();
            assertEquals(0.36, pool.getAsJsonArray("conditions").get(0).getAsJsonObject().get("chance").getAsDouble());
            assertEquals(SurveyMaps.ALL.stream().map(entry -> entry.item().getId().toString()).sorted().toList(),
                    pool.getAsJsonArray("entries").asList().stream()
                            .map(entry -> entry.getAsJsonObject().get("name").getAsString()).sorted().toList());
        }
    }

    @Test
    void cartographerOffersEveryMapOfAnActiveDeposit() {
        RandomSource random = RandomSource.create(1);
        for (boolean ring : List.of(true, false)) {
            Set<Item> offered = Stream.generate(() -> SurveyEvents.mapOffer(ring).getOffer(null, random)).limit(500)
                    .map(offer -> offer.getResult().getItem()).collect(Collectors.toSet());
            assertEquals(SurveyMaps.ALL.stream().filter(entry -> entry.item().get().ring() == ring)
                    .filter(entry -> OreConfig.resolved().active(entry.depositId()))
                    .map(entry -> (Item) entry.item().get()).collect(Collectors.toSet()), offered);
        }
    }
}
