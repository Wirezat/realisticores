package de.wirezat.realisticores.compat.jei;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.wirezat.realisticores.RealisticOres;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.resources.ResourceLocation;

/** Reads what the blocks of this mod drop from the loot tables shipped in the mod jar. */
final class BlockDrops {
    private BlockDrops() {
    }

    /**
     * Lists the items a block can drop, with or without silk touch.
     *
     * @param block block id
     * @return item ids, empty for blocks of other mods and blocks without a loot table
     */
    static List<String> of(String block) {
        ResourceLocation id = ResourceLocation.tryParse(block);
        if (id == null || !id.getNamespace().equals(RealisticOres.MOD_ID)) {
            return List.of();
        }
        try (InputStream stream = BlockDrops.class.getResourceAsStream(
                "/data/" + RealisticOres.MOD_ID + "/loot_table/blocks/" + id.getPath() + ".json")) {
            return stream == null ? List.of()
                    : items(JsonParser.parseReader(new InputStreamReader(stream, StandardCharsets.UTF_8))).toList();
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot read the loot table of " + block, e);
        }
    }

    /**
     * Collects the item entries of a part of a loot table.
     *
     * @param json the part
     * @return ids of the items named in its entries at any depth
     */
    private static Stream<String> items(JsonElement json) {
        if (json.isJsonArray()) {
            return json.getAsJsonArray().asList().stream().flatMap(BlockDrops::items);
        }
        if (!json.isJsonObject()) {
            return Stream.empty();
        }
        JsonObject object = json.getAsJsonObject();
        if (object.has("type") && object.get("type").getAsString().equals("minecraft:item")) {
            return Stream.of(object.get("name").getAsString());
        }
        return object.asMap().values().stream().flatMap(BlockDrops::items);
    }
}
