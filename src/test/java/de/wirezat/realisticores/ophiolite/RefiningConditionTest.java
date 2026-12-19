package de.wirezat.realisticores.ophiolite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.OreConfig;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.conditions.ICondition;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class RefiningConditionTest {
    private static void set(boolean osmium, boolean iridium) {
        OreConfig.SPEC.getValues().<ModConfigSpec.BooleanValue>get("deposits.ophiolite.osmium").set(osmium);
        OreConfig.SPEC.getValues().<ModConfigSpec.BooleanValue>get("deposits.ophiolite.iridium").set(iridium);
    }

    private static boolean kept(String recipe) throws IOException {
        try (InputStream in = RefiningConditionTest.class.getResourceAsStream(
                "/data/realisticores/recipe/" + recipe + ".json")) {
            assertNotNull(in, recipe);
            String json = new String(in.readAllBytes(), StandardCharsets.UTF_8);
            assertTrue(json.contains("\"type\": \"realisticores:refining\""), json);
            String metal = json.split("\"metal\": \"")[1].split("\"")[0];
            return new RefiningCondition(metal).test(ICondition.IContext.EMPTY);
        }
    }

    @AfterEach
    void switchOn() {
        set(true, true);
    }

    @Test
    void osmiumSwitchDecidesTheOsmiumRecipe() throws IOException {
        set(true, false);
        assertEquals(true, kept("raw_osmium"));
        set(false, true);
        assertEquals(false, kept("raw_osmium"));
    }

    @Test
    void iridiumSwitchDecidesTheIridiumRecipes() throws IOException {
        set(false, true);
        assertEquals(true, kept("raw_iridium_from_smelting_osmiridium"));
        assertEquals(true, kept("raw_iridium_from_blasting_osmiridium"));
        set(true, false);
        assertEquals(false, kept("raw_iridium_from_smelting_osmiridium"));
        assertEquals(false, kept("raw_iridium_from_blasting_osmiridium"));
    }
}
