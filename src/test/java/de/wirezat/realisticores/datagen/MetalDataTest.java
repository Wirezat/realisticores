package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.metal.Metal;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

class MetalDataTest {
    private static String resource(String path) throws IOException {
        try (InputStream in = MetalDataTest.class.getResourceAsStream("/" + path + ".json")) {
            assertNotNull(in, path);
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, path);
    }

    @ParameterizedTest
    @EnumSource(Metal.class)
    void metalIsRegistered(Metal metal) {
        assertTrue(BuiltInRegistries.ITEM.containsKey(id(metal.ingotId())));
        assertTrue(BuiltInRegistries.ITEM.containsKey(id(metal.nuggetId())));
        assertTrue(BuiltInRegistries.ITEM.containsKey(id(metal.id() + "_block")));
        assertTrue(BuiltInRegistries.BLOCK.containsKey(id(metal.id() + "_block")));
    }

    @ParameterizedTest
    @EnumSource(Metal.class)
    void metalHasTagsLootAndModels(Metal metal) throws IOException {
        String name = "realisticores:" + metal.id();
        assertTrue(resource("data/c/tags/item/ingots/" + metal.tag()).contains("realisticores:" + metal.ingotId()));
        assertTrue(resource("data/c/tags/item/nuggets/" + metal.tag()).contains("realisticores:" + metal.nuggetId()));
        assertTrue(resource("data/c/tags/item/storage_blocks/" + metal.tag()).contains(name + "_block"));
        assertTrue(resource("data/c/tags/block/storage_blocks/" + metal.tag()).contains(name + "_block"));
        assertTrue(resource("data/c/tags/item/ingots").contains("#c:ingots/" + metal.tag()));
        assertTrue(resource("data/c/tags/item/nuggets").contains("#c:nuggets/" + metal.tag()));
        assertTrue(resource("data/minecraft/tags/block/mineable/pickaxe").contains(name + "_block"));
        assertTrue(resource("data/minecraft/tags/block/needs_stone_tool").contains(name + "_block"));
        assertTrue(resource("data/realisticores/loot_table/blocks/" + metal.id() + "_block").contains(name + "_block"));
        assertTrue(resource("assets/realisticores/models/item/" + metal.ingotId())
                .contains("realisticores:item/" + metal.ingotId()));
        assertTrue(resource("assets/realisticores/models/item/" + metal.nuggetId())
                .contains("realisticores:item/" + metal.nuggetId()));
        assertTrue(resource("assets/realisticores/models/block/" + metal.id() + "_block")
                .contains("realisticores:block/" + metal.id() + "_block"));
    }

    @Test
    void copperNuggetHasTagAndModel() throws IOException {
        assertTrue(resource("data/c/tags/item/nuggets/copper").contains("realisticores:copper_nugget"));
        assertTrue(resource("assets/realisticores/models/item/copper_nugget")
                .contains("realisticores:item/copper_nugget"));
    }
}
