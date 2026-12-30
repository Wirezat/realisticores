package de.wirezat.realisticores.client.book;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.indicator.Indicators;
import de.wirezat.realisticores.ore.BlockIds;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.world.item.ItemStack;

/** The items that stand for ores, deposits and grains in the book. */
final class BookIcons {
    private static final String LEY_STONE = "realisticores:ley_stone";
    private static final Map<String, String> DEPOSIT_ORES = Map.ofEntries(Map.entry("beach_placer", "zircon"),
            Map.entry("bog_iron", "bog_iron"), Map.entry("coal_basin", "coal"),
            Map.entry("evaporite_basin", "rock_salt"), Map.entry("granite_greisen", "cassiterite"),
            Map.entry("impact_crater", "meteoric_iron"), Map.entry("iron_formation", "hematite"),
            Map.entry("kimberlite_pipe", "diamond"), Map.entry("laterite", "bauxite"),
            Map.entry("mafic_intrusion", "pentlandite"), Map.entry("ophiolite", "podiform_chromite"),
            Map.entry("ore_veins", "cinnabar"), Map.entry("porphyry_copper", "malachite"),
            Map.entry("salt_pan", "salt_crust"));

    private BookIcons() {
    }

    /**
     * Finds the block of an ore.
     *
     * @param ore ore id
     * @return the first of its blocks that is in the game, empty if none is
     */
    static ItemStack ore(String ore) {
        Stream<String> own = Optional.ofNullable(OreConfig.registry().ores().get(ore)).stream()
                .map(definition -> definition.block());
        Stream<String> zones = OreConfig.registry().deposits().values().stream()
                .flatMap(deposit -> deposit.minerals().stream()).filter(mineral -> mineral.ore().equals(ore))
                .flatMap(mineral -> mineral.zoneBlocks().values().stream());
        return Stream.concat(own, zones).flatMap(id -> BlockIds.block(id).stream()).findFirst()
                .map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    /**
     * Finds the block that stands for a deposit.
     *
     * @param deposit deposit id
     * @return the block of its best known ore, for ley lines their stone
     */
    static ItemStack deposit(String deposit) {
        return DEPOSIT_ORES.containsKey(deposit) ? ore(DEPOSIT_ORES.get(deposit))
                : BlockIds.block(LEY_STONE).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    /**
     * Finds the item of a grain.
     *
     * @param grain indicator id
     * @return the item, empty for a grain the mod no longer has
     */
    static ItemStack grain(String grain) {
        return Indicators.all().stream().filter(indicator -> indicator.id().equals(grain)).findFirst()
                .map(Indicators::item).map(ItemStack::new).orElse(ItemStack.EMPTY);
    }

    /**
     * Finds how far a grain travels from a deposit.
     *
     * @param deposit deposit id
     * @param grain indicator id
     * @return distance in blocks
     */
    static int reach(String deposit, String grain) {
        return OreConfig.registry().deposits().get(deposit).indicators().stream()
                .filter(indicator -> indicator.id().equals(grain)).mapToInt(indicator -> (int) indicator.length())
                .findFirst().orElse(0);
    }
}
