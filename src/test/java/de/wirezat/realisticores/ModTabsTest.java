package de.wirezat.realisticores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.casting.ModCasting;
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
        List<Item> registered = Stream.concat(Stream.concat(ModBlocks.blockItems().stream(),
                ModItems.items().stream()).map(holder -> (Item) holder.get()),
                ModCasting.METALS.stream().map(metal -> metal.bucket().get())).toList();
        assertEquals(registered.stream().sorted(ModTabsTest::byId).toList(),
                shown.stream().sorted(ModTabsTest::byId).toList());
    }

    @Test
    void everySectionIsASubtab() {
        assertEquals(List.copyOf(ModTabs.sections(VanillaRegistries.createLookup()).keySet()), ModTabs.SECTIONS);
    }

    @Test
    void bogIronSectionHoldsItsFinds() {
        List<Item> bogIron = ModTabs.sections(VanillaRegistries.createLookup()).get("bog_iron").stream()
                .map(ItemStack::getItem).toList();
        assertTrue(bogIron.containsAll(List.of(ModItems.RAW_LIMONITE.get(), ModBlocks.BOG_IRON_ORE.asItem(),
                ModBlocks.GRASSY_BOG_IRON_ORE.asItem(),
                ModItems.PYRITE_STRIKER.get())));
    }

    @Test
    void ironFormationSectionHoldsItsFinds() {
        List<Item> section = ModTabs.sections(VanillaRegistries.createLookup()).get("iron_formation").stream()
                .map(ItemStack::getItem).toList();
        assertTrue(section.containsAll(List.of(ModBlocks.QUARTZITE.asItem(), ModBlocks.HEMATITE_ORE.asItem(),
                ModBlocks.MAGNETITE_ORE.asItem(), ModBlocks.PYROLUSITE_ORE.asItem(), ModBlocks.RED_EARTH.asItem(),
                ModItems.RAW_HEMATITE.get(), ModItems.RAW_MAGNETITE.get(), ModItems.TIGERS_EYE.get())));
    }

    private static int byId(Item a, Item b) {
        return a.toString().compareTo(b.toString());
    }
}
