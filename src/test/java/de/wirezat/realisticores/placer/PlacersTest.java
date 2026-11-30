package de.wirezat.realisticores.placer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import de.wirezat.realisticores.ModBlocks;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PlacersTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void findsPlacerOfMineralAndHost() {
        assertEquals(Optional.of(ModBlocks.GOLD_PLACER_GRAVEL.get()), Placers.of("gold", Blocks.GRAVEL));
        assertEquals(Optional.of(ModBlocks.MAGNETITE_PLACER_SAND.get()), Placers.of("magnetite", Blocks.SAND));
        assertEquals(Optional.of("gold"), Placers.mineral(ModBlocks.GOLD_PLACER_GRAVEL.get()));
        assertEquals(Optional.of(Blocks.GRAVEL), Placers.host(ModBlocks.GOLD_PLACER_GRAVEL.get()));
    }

    @Test
    void findsGreisenPlacers() {
        assertEquals(Optional.of(ModBlocks.CASSITERITE_PLACER_SAND.get()), Placers.of("cassiterite", Blocks.SAND));
        assertEquals(Optional.of(ModBlocks.TOPAZ_PLACER_GRAVEL.get()), Placers.of("topaz", Blocks.GRAVEL));
    }

    @Test
    void noPlacerForOtherMineralsOrHosts() {
        assertTrue(Placers.of("chalcopyrite", Blocks.GRAVEL).isEmpty());
        assertTrue(Placers.of("gold", Blocks.STONE).isEmpty());
        assertTrue(Placers.mineral(Blocks.GRAVEL).isEmpty());
    }

    @Test
    void placerDropsHostUnlessSilkTouch() throws IOException {
        InputStream loot = PlacersTest.class
                .getResourceAsStream("/data/realisticores/loot_table/blocks/gold_placer_gravel.json");
        assertNotNull(loot);
        String entries = JsonParser.parseReader(new InputStreamReader(loot, StandardCharsets.UTF_8))
                .getAsJsonObject().getAsJsonArray("pools").get(0).getAsJsonObject().getAsJsonArray("entries").get(0)
                .toString();
        assertTrue(entries.contains("minecraft:alternatives"), entries);
        assertTrue(entries.contains("minecraft:silk_touch"), entries);
        assertTrue(entries.contains("realisticores:gold_placer_gravel"), entries);
        assertTrue(entries.contains("\"minecraft:gravel\""), entries);
    }
}
