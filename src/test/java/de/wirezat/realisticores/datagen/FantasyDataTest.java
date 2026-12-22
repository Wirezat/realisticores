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

    @Test
    void everyImpactBlockHasLootAndMiningTag() throws IOException {
        String mining = data("minecraft/tags/block/mineable/pickaxe") + data("minecraft/tags/block/mineable/shovel");
        for (String block : List.of("impact_breccia", "impact_melt_glass", "meteorite", "melt_glass_starrite_ore",
                "strewn_starrite_ore", "stellarite_ore", "meteorite_unobtainium_ore", "meteorite_quadrillum_ore",
                "breccia_adamantite_ore")) {
            data("realisticores/loot_table/blocks/" + block);
            assertTrue(mining.contains("realisticores:" + block), block);
        }
    }

    @Test
    void impactOresCarryTheirOreTags() throws IOException {
        assertTrue(data("c/tags/block/ores/starrite").contains("realisticores:strewn_starrite_ore"));
        assertTrue(data("mythicmetals/tags/block/ores/starrite").contains("realisticores:melt_glass_starrite_ore"));
        assertTrue(data("c/tags/block/ores/stellarite").contains("realisticores:stellarite_ore"));
        assertTrue(data("mythicmetals/tags/block/ores/unobtainium")
                .contains("realisticores:meteorite_unobtainium_ore"));
        assertTrue(data("c/tags/block/ores/quadrillum").contains("realisticores:meteorite_quadrillum_ore"));
        assertTrue(data("mythicmetals/tags/block/ores/adamantite").contains("realisticores:breccia_adamantite_ore"));
        assertTrue(data("mythicmetals/tags/item/starrite").contains("realisticores:starrite_crystal"));
        assertTrue(data("mythicmetals/tags/item/unobtainium").contains("realisticores:raw_unobtainium"));
    }

    @Test
    void stellariteDropsItsPieceOnlyWithoutSilkTouch() throws IOException {
        String loot = data("realisticores/loot_table/blocks/stellarite_ore");
        assertTrue(loot.contains("minecraft:silk_touch"));
        assertTrue(loot.contains("realisticores:stellarite_piece_raw"));
        assertTrue(loot.contains("minecraft:survives_explosion"));
    }

    @Test
    void rawMeteoricIronSmeltsToIronIngot() throws IOException {
        assertTrue(data("realisticores/recipe/iron_ingot_from_smelting_raw_meteoric_iron")
                .contains("minecraft:iron_ingot"));
        assertTrue(data("realisticores/recipe/iron_ingot_from_blasting_raw_meteoric_iron")
                .contains("realisticores:raw_meteoric_iron"));
        assertTrue(data("c/tags/item/raw_materials/iron").contains("realisticores:raw_meteoric_iron"));
    }

    @Test
    void everyLeyBlockHasLoot() throws IOException {
        for (String block : List.of("ley_stone", "ley_runic_stone_ore", "ley_arcane_crystal_ore", "ley_runite_ore",
                "depleted_runite_rock", "lunar_ore", "verglas_crust")) {
            data("realisticores/loot_table/blocks/" + block);
        }
    }

    @Test
    void depletedRuniteRockDropsNothing() throws IOException {
        assertFalse(data("realisticores/loot_table/blocks/depleted_runite_rock").contains("pools"));
    }

    @Test
    void leyOresDropTheirMineral() throws IOException {
        assertTrue(data("realisticores/loot_table/blocks/verglas_crust").contains("realisticores:verglas_shard"));
        assertTrue(data("realisticores/loot_table/blocks/lunar_ore").contains("realisticores:lunar_shard"));
    }

    @Test
    void runiteOreGivesOnlyRawRuniteEvenWithSilkTouch() throws IOException {
        String loot = data("realisticores/loot_table/blocks/ley_runite_ore");
        assertTrue(loot.contains("realisticores:raw_runite"));
        assertFalse(loot.contains("silk_touch"));
        assertFalse(loot.contains("\"name\": \"realisticores:ley_runite_ore\""));
    }
}
