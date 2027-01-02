package de.wirezat.realisticores.casting;

import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/**
 * A metal the furnaces give out as a liquid.
 *
 * @param id name of the metal such as {@code truesilver}
 * @param tag name of the metal in the common tags such as {@code mythril}
 * @param ownItems items the liquid turns into unless a data pack names others
 * @param source main liquid, resting, which all others turn into
 * @param others further resting liquids of the metal in alphabetical order
 */
public record MoltenMetal(String id, String tag, Supplier<CastItems> ownItems, Supplier<? extends Fluid> source,
        List<Fluid> others) {
    /**
     * Creates a metal with a single liquid.
     *
     * @param id name of the metal
     * @param tag name of the metal in the common tags
     * @param ownItems items the liquid turns into unless a data pack names others
     * @param source resting liquid
     */
    MoltenMetal(String id, String tag, Supplier<CastItems> ownItems, Supplier<? extends Fluid> source) {
        this(id, tag, ownItems, source, List.of());
    }

    /**
     * Lists all liquids of the metal.
     *
     * @return resting liquids, the main one first
     */
    public List<Fluid> liquids() {
        return Stream.concat(Stream.of(source.get()), others.stream()).toList();
    }

    /**
     * Tells whether a liquid is this metal.
     *
     * @param liquid resting liquid
     * @return true if it is one of its liquids
     */
    boolean has(Fluid liquid) {
        return source.get() == liquid || others.contains(liquid);
    }

    /**
     * Reads what a data pack says about the metal.
     *
     * @param type the data map
     * @param <T> type of its values
     * @return the entry of the first liquid that has one, empty without an entry
     */
    public <T> Optional<T> data(DataMapType<Fluid, T> type) {
        return liquids().stream().map(liquid -> liquid.builtInRegistryHolder().getData(type)).filter(Objects::nonNull)
                .findFirst();
    }

    /**
     * Gives the items the liquid turns into.
     *
     * @return the items of the data map {@code cast_items}, the metal's own without an entry
     */
    public CastItems castItems() {
        return data(ModCasting.CAST_ITEMS).orElseGet(ownItems);
    }

    /**
     * Gives the bucket full of the liquid.
     *
     * @return the item, air if the liquid has none
     */
    public Item bucket() {
        return source.get().getBucket();
    }

    /**
     * Gives the smallest amount a furnace gives out, so that every rest in it is a whole item.
     *
     * @return amount in mB of a nugget, or of an ingot if the metal has no nugget
     */
    public int step() {
        return castItems().nugget().isPresent() ? Melt.NUGGET : Melt.INGOT;
    }

    /**
     * Gives the items some of the metal cools down to in a furnace.
     *
     * @param amount amount in mB
     * @return nuggets, or ingots if the metal has no nugget
     */
    public ItemStack cooled(int amount) {
        CastItems items = castItems();
        return new ItemStack(items.nugget().orElse(items.ingot()), amount / step());
    }
}
