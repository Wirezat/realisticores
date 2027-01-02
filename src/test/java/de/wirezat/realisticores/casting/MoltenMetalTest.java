package de.wirezat.realisticores.casting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.wirezat.realisticores.metal.Metal;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.FlowingFluid;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class MoltenMetalTest {
    private static TagKey<Item> tag(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }

    private static List<Holder<Item>> holders(Item item) {
        return List.of(BuiltInRegistries.ITEM.wrapAsHolder(item));
    }

    private static JsonObject json(String path) throws IOException {
        try (var in = MoltenMetalTest.class.getResourceAsStream("/" + path + ".json")) {
            assertNotNull(in, path);
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    @BeforeAll
    static void bindTags() {
        BuiltInRegistries.ITEM.bindTags(Map.of(
                tag("nuggets/iron"), holders(Items.IRON_NUGGET),
                tag("ingots/iron"), holders(Items.IRON_INGOT),
                tag("storage_blocks/iron"), holders(Items.IRON_BLOCK),
                tag("ingots/mythril"), holders(Items.BRICK),
                tag("ingots/tungsten"), holders(Metal.TUNGSTEN.ingot().get()),
                tag("ingots/netherite"), holders(Items.NETHERITE_INGOT)));
    }

    private static int amount(Item item, int count) {
        return Melt.of(new ItemStack(item, count)).map(Melt::amount).orElse(0);
    }

    @Test
    void tagsTellMetalAndAmount() {
        assertEquals(10, amount(Items.IRON_NUGGET, 1));
        assertEquals(90, amount(Items.IRON_INGOT, 1));
        assertEquals(810, amount(Items.IRON_BLOCK, 1));
        assertEquals(360, amount(Items.IRON_INGOT, 4));
        assertEquals(90, amount(Items.NETHERITE_INGOT, 1));
        assertEquals("iron", Melt.of(new ItemStack(Items.IRON_INGOT)).orElseThrow().metal().id());
    }

    @Test
    void foreignItemCountsByItsTag() {
        assertEquals("truesilver", Melt.of(new ItemStack(Items.BRICK)).orElseThrow().metal().id());
    }

    @Test
    void solidMetalsAndOtherItemsDoNotMelt() {
        assertEquals(Optional.empty(), Melt.of(new ItemStack(Metal.TUNGSTEN.ingot().get())));
        assertEquals(Optional.empty(), Melt.of(new ItemStack(Items.DIRT)));
        assertEquals(Optional.empty(), Melt.of(ItemStack.EMPTY));
    }

    @Test
    void everyMetalHasItemsColorTagsAndNames() throws IOException {
        assertEquals(34, ModCasting.METALS.size());
        JsonObject colors = json("data/realisticores/data_maps/item/melt_color").getAsJsonObject("values");
        JsonObject english = json("assets/realisticores/lang/en_us");
        JsonObject german = json("assets/realisticores/lang/de_de");
        for (MoltenMetal metal : ModCasting.METALS) {
            CastItems items = metal.castItems();
            assertEquals(metal.id().equals("netherite"), items.nugget().isEmpty(), metal.id());
            for (Item item : List.of(items.nugget().orElse(items.ingot()), items.ingot(),
                    items.block().orElseThrow(), metal.bucket())) {
                assertNotEquals(Items.AIR, item, metal.id());
            }
            assertTrue(colors.has(BuiltInRegistries.ITEM.getKey(items.ingot()).toString()), metal.id());
            assertTrue(json("data/c/tags/fluid/molten_" + metal.tag()).toString()
                    .contains("realisticores:molten_" + metal.id()), metal.id());
            for (JsonObject names : List.of(english, german)) {
                assertTrue(names.has(metal.source().get().getFluidType().getDescriptionId()), metal.id());
                assertTrue(names.has(metal.bucket().getDescriptionId()), metal.id());
            }
            FlowingFluid liquid = (FlowingFluid) metal.source().get();
            assertEquals(liquid, ((FlowingFluid) liquid.getFlowing()).getSource());
        }
    }
}
