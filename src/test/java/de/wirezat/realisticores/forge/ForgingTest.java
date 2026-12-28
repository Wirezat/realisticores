package de.wirezat.realisticores.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import de.wirezat.realisticores.ModItems;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class ForgingTest {
    private static Forging shipped(String input) throws IOException {
        try (Reader reader = new InputStreamReader(ForgingTest.class.getResourceAsStream(
                "/data/realisticores/data_maps/item/forging.json"), StandardCharsets.UTF_8)) {
            JsonObject values = JsonParser.parseReader(reader).getAsJsonObject().getAsJsonObject("values");
            return Forging.CODEC.parse(JsonOps.INSTANCE, values.get(input)).getOrThrow();
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"realisticores:iron_bloom", "realisticores:raw_meteoric_iron"})
    void wholeStackIsForgedAtOnce(String input) throws IOException {
        ItemStack left = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(input)), 16);
        ItemStack out = Forging.resultFor(shipped(input), left, ItemStack.EMPTY);
        assertTrue(out.is(Items.IRON_INGOT));
        assertEquals(16, out.getCount());
    }

    @Test
    void itemsWithoutAnEntryAreNotForged() {
        assertTrue(Forging.resultFor(null, new ItemStack(Items.STICK), ItemStack.EMPTY).isEmpty());
    }

    @Test
    void forgingNeedsAnEmptyRightSlot() throws IOException {
        Forging forging = shipped("realisticores:iron_bloom");
        ItemStack bloom = new ItemStack(ModItems.IRON_BLOOM.get());
        assertTrue(Forging.resultFor(forging, bloom, new ItemStack(Items.STICK)).isEmpty());
    }

    @Test
    void breakChanceGrowsWithTheStack() {
        assertEquals(0.02F, Forging.breakChance(0.02F, 1), 1e-4F);
        assertEquals(0.276F, Forging.breakChance(0.02F, 16), 1e-3F);
    }
}
