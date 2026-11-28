package de.wirezat.realisticores;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.Stream;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.junit.jupiter.api.Test;

class ModTabsTest {
    @Test
    void everyModItemAppearsOnceInTheCreativeTab() {
        List<Item> shown = ModTabs.sections(VanillaRegistries.createLookup()).values().stream()
                .flatMap(List::stream).map(ItemStack::getItem).toList();
        List<Item> registered = Stream.concat(ModBlocks.blockItems().stream(), ModItems.items().stream())
                .map(holder -> (Item) holder.get()).toList();
        assertEquals(registered.stream().sorted(ModTabsTest::byId).toList(),
                shown.stream().sorted(ModTabsTest::byId).toList());
    }

    private static int byId(Item a, Item b) {
        return a.toString().compareTo(b.toString());
    }
}
