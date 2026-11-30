package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.world.item.DyeColor;
import org.junit.jupiter.api.Test;

class GreisenRecipesTest {
    private static String recipe(String name) throws IOException {
        return data("recipe/" + name);
    }

    private static String data(String path) throws IOException {
        try (InputStream in = GreisenRecipesTest.class
                .getResourceAsStream("/data/realisticores/" + path + ".json")) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void arrowsOfPoisonFromArsenopyrite() throws IOException {
        String json = recipe("poison_arrows_from_arsenopyrite");
        assertTrue(json.contains("\"minecraft:tipped_arrow\""), json);
        assertTrue(json.contains("\"count\": 8"), json);
        assertTrue(json.contains("minecraft:poison"), json);
        assertTrue(json.contains("realisticores:arsenopyrite"), json);
    }

    @Test
    void redFireworkStarFromZinnwaldite() throws IOException {
        String json = recipe("red_firework_star_from_zinnwaldite");
        assertTrue(json.contains("\"minecraft:firework_star\""), json);
        assertTrue(json.contains(Integer.toString(DyeColor.RED.getFireworkColor())), json);
        assertTrue(json.contains("minecraft:gunpowder"), json);
    }

    @Test
    void greisenMineralsGiveDyes() throws IOException {
        for (String name : new String[] {"brown_dye_from_cassiterite", "black_dye_from_wolframite",
                "purple_dye_from_fluorite", "light_blue_dye_from_scheelite"}) {
            recipe(name);
        }
    }

    @Test
    void spyglassFromTopaz() throws IOException {
        String json = recipe("spyglass_from_topaz");
        assertTrue(json.contains("\"minecraft:spyglass\""), json);
        assertTrue(json.contains("realisticores:topaz"), json);
        assertTrue(json.contains("c:ingots/copper"), json);
    }

    @Test
    void sphaleriteRoastsToZincWhite() throws IOException {
        for (String name : new String[] {"white_dye_from_smelting_sphalerite", "white_dye_from_blasting_sphalerite"}) {
            assertTrue(recipe(name).contains("\"minecraft:white_dye\""), name);
        }
    }

    @Test
    void marbleLapisDropsLikeVanillaLapis() throws IOException {
        String json = data("loot_table/blocks/marble_lapis_ore");
        assertTrue(json.contains("\"min\": 4.0") && json.contains("\"max\": 9.0"), json);
        assertTrue(json.contains("minecraft:lapis_lazuli"), json);
    }
}
