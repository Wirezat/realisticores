package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.wirezat.realisticores.advancement.DepositFinds;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.Deposits;
import de.wirezat.realisticores.survey.SurveyMaps;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import org.junit.jupiter.api.Test;

class AdvancementsTest {
    private static final Set<String> IDS = Set.of("root", "pan", "grains", "beach_placer", "map", "all", "salt_pan",
            "evaporite", "emerald", "coal_basin", "anthracite", "laterite", "ophiolite", "mafic", "platinum",
            "porphyry", "crucible", "greisen", "ore_veins", "cinnabar", "bronze_anvil", "shaft_furnace",
            "phlegethon_forge", "bog_iron",
            "iron", "iron_formation", "tigers_eye", "kimberlite", "diamond", "press", "impact", "ley_line");
    private static final Map<String, String> SHORT_NAMES = Map.of("evaporite_basin", "evaporite",
            "granite_greisen", "greisen", "impact_crater", "impact", "kimberlite_pipe", "kimberlite",
            "mafic_intrusion", "mafic", "porphyry_copper", "porphyry");

    private static JsonObject read(String path) throws IOException {
        try (InputStream in = AdvancementsTest.class.getResourceAsStream(path)) {
            assertNotNull(in, path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static JsonObject advancement(String id) throws IOException {
        return read("/data/realisticores/advancement/" + id + ".json");
    }

    private static Set<String> blocks(JsonElement criterion) {
        assertEquals("realisticores:block_mined", criterion.getAsJsonObject().get("trigger").getAsString());
        JsonElement blocks = criterion.getAsJsonObject().getAsJsonObject("conditions").get("blocks");
        return blocks.isJsonArray()
                ? blocks.getAsJsonArray().asList().stream().map(JsonElement::getAsString).collect(Collectors.toSet())
                : Set.of(blocks.getAsString());
    }

    private static Set<String> finds(String depositId) {
        return DepositFinds.blocks(depositId).stream().map(block -> BuiltInRegistries.BLOCK.getKey(block).toString())
                .collect(Collectors.toSet());
    }

    @Test
    void everyDepositHasAnAdvancement() throws IOException {
        for (DepositType type : Deposits.ALL) {
            JsonObject criteria = advancement(SHORT_NAMES.getOrDefault(type.id(), type.id()))
                    .getAsJsonObject("criteria");
            assertEquals(1, criteria.size(), type.id());
            assertEquals(finds(type.id()), blocks(criteria.asMap().values().iterator().next()), type.id());
        }
    }

    @Test
    void theCollectionNeedsEveryMappedDeposit() throws IOException {
        JsonObject all = advancement("all");
        Set<String> mapped = SurveyMaps.ALL.stream().map(SurveyMaps.Entry::depositId).collect(Collectors.toSet());
        assertEquals(mapped, all.getAsJsonObject("criteria").keySet());
        for (String id : mapped) {
            assertEquals(finds(id), blocks(all.getAsJsonObject("criteria").get(id)), id);
        }
        List<JsonElement> requirements = all.getAsJsonArray("requirements").asList();
        assertEquals(mapped.size(), requirements.size());
        assertEquals(mapped, requirements.stream().map(group -> group.getAsJsonArray().getAsString())
                .collect(Collectors.toSet()));
    }

    @Test
    void everyAdvancementHasTextsAndAParent() throws IOException {
        for (String language : List.of("en_us", "de_de")) {
            JsonObject texts = read("/assets/realisticores/lang/" + language + ".json");
            for (String id : IDS) {
                assertTrue(texts.has("advancements.realisticores." + id + ".title"), language + " " + id);
                assertTrue(texts.has("advancements.realisticores." + id + ".description"), language + " " + id);
            }
        }
        for (String id : IDS) {
            JsonObject advancement = advancement(id);
            if (id.equals("root")) {
                assertFalse(advancement.has("parent"));
            } else {
                String parent = advancement.get("parent").getAsString();
                assertTrue(parent.startsWith("realisticores:") && IDS.contains(parent.substring(14)), id);
            }
        }
    }
}
