package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;

class FantasyDataTest {
    private static final Map<String, List<String>> BLOCKS = Map.of(
            "orichalcum", List.of("peridotite_orichalcum_ore"),
            "adamantite", List.of("kimberlite_adamantite_ore"),
            "carmot", List.of("cap_carmot_ore", "gypsum_carmot_ore"),
            "quadrillum", List.of("banded_quadrillum_ore"),
            "truesilver", List.of("vein_quartz_truesilver_ore"),
            "aquarium", List.of("lake_aquarium_ore"),
            "banglum", List.of("clinker_banglum_ore"));
    private static final Map<String, String> MOD_MATERIAL = Map.of("truesilver", "mythril");

    private static String data(String path) throws IOException {
        try (InputStream in = FantasyDataTest.class.getResourceAsStream("/data/" + path + ".json")) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    @Test
    void everyFantasyOreHasBlockRawItemAndTags() throws IOException {
        for (Map.Entry<String, List<String>> ore : BLOCKS.entrySet()) {
            String material = MOD_MATERIAL.getOrDefault(ore.getKey(), ore.getKey());
            String raw = "realisticores:raw_" + ore.getKey();
            assertTrue(data("c/tags/item/raw_materials/" + material).contains(raw), raw);
            assertTrue(data("mythicmetals/tags/item/raw_materials/" + material).contains(raw), raw);
            for (String block : ore.getValue()) {
                assertTrue(data("realisticores/loot_table/blocks/" + block).contains(raw), block);
                String id = "realisticores:" + block;
                assertTrue(data("c/tags/block/ores/" + material).contains(id), block);
                assertTrue(data("mythicmetals/tags/block/ores/" + material).contains(id), block);
            }
        }
        assertTrue(data("c/tags/item/raw_materials/mithril").contains("realisticores:raw_truesilver"));
        assertTrue(data("c/tags/block/ores/mithril").contains("realisticores:vein_quartz_truesilver_ore"));
    }

    @Test
    void motherBlocksDropNothing() throws IOException {
        for (String block : List.of("morkite_budding_coal", "morkite_budding_anthracite", "prometheum_root_soil")) {
            assertFalse(data("realisticores/loot_table/blocks/" + block).contains("pools"), block);
        }
    }

    @Test
    void clusterGivesCrystalAndTuberGivesRawOnlyWhenRipe() throws IOException {
        assertTrue(data("realisticores/loot_table/blocks/morkite_cluster").contains("realisticores:morkite_crystal"));
        String tuber = data("realisticores/loot_table/blocks/prometheum_tuber");
        assertTrue(tuber.contains("realisticores:raw_prometheum"));
        assertTrue(tuber.contains("\"age\": \"2\""), tuber);
    }

    @Test
    void growingOresHaveTags() throws IOException {
        assertTrue(data("mythicmetals/tags/item/morkite").contains("realisticores:morkite_crystal"));
        assertTrue(data("c/tags/item/raw_materials/prometheum").contains("realisticores:raw_prometheum"));
        assertTrue(data("mythicmetals/tags/item/raw_materials/prometheum").contains("realisticores:raw_prometheum"));
        assertTrue(data("c/tags/block/ores/morkite").contains("realisticores:morkite_budding_coal"));
        assertTrue(data("mythicmetals/tags/block/ores/prometheum").contains("realisticores:prometheum_root_soil"));
    }
}
