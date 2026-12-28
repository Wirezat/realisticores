package de.wirezat.realisticores.compat.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.ore.DepositRegistry;
import de.wirezat.realisticores.ore.DepositSwitch;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.Deposits;
import de.wirezat.realisticores.ore.Mineral;
import de.wirezat.realisticores.porphyry.PorphyryCopper;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class DepositCategoryTest {
    private static final DepositRegistry REGISTRY = DepositRegistry.load();
    private static final String ASSETS = "/assets/realisticores/";

    private static List<DepositCategory.Recipe> porphyry(boolean enabled, String disabledOre) {
        Set<String> ores = REGISTRY.deposits().get(PorphyryCopper.ID).minerals().stream().map(Mineral::ore)
                .filter(ore -> !ore.equals(disabledOre)).collect(Collectors.toSet());
        return DepositCategory.Recipe.all(OreConfig.resolve(REGISTRY, List.of(), List.of(), List.of(),
                Map.of(PorphyryCopper.ID, new DepositSwitch(enabled, ores)), List.of(), mod -> true));
    }

    private static JsonObject lang(String language) throws IOException {
        try (Reader reader = new InputStreamReader(DepositCategoryTest.class.getResourceAsStream(
                ASSETS + "lang/" + language + ".json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    void showsEveryBlockOfAnOreInOneSlot() {
        List<DepositCategory.Recipe> recipes = porphyry(true, "");
        assertEquals(1, recipes.size());
        assertEquals(7, recipes.getFirst().ores().size());
        assertTrue(recipes.getFirst().ores().stream().anyMatch(stacks -> stacks.size() == 4));
    }

    @Test
    void leavesOutDisabledDepositsAndOres() {
        assertTrue(porphyry(false, "").isEmpty());
        assertEquals(6, porphyry(true, "pyrite").getFirst().ores().size());
    }

    @Test
    void everyDepositHasTextsThatFit() throws IOException {
        for (String language : List.of("en_us", "de_de")) {
            JsonObject lang = lang(language);
            for (DepositType type : Deposits.ALL) {
                String key = "jei.realisticores.deposit." + type.id();
                assertTrue(lang.has(key + ".name"), language + " " + key);
                assertTrue(lang.has(key + ".text"), language + " " + key);
                assertTrue(lang.get(key + ".text").getAsString().length() <= 270, language + " " + key);
            }
        }
        for (DepositType type : Deposits.ALL) {
            assertNotNull(DepositCategoryTest.class.getResource(
                    ASSETS + "textures/gui/deposit/" + type.id() + ".png"), type.id());
        }
    }
}
