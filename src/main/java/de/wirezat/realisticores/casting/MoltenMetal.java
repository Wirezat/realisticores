package de.wirezat.realisticores.casting;

import java.util.function.Supplier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;

/**
 * A metal the furnaces give out as a liquid.
 *
 * @param id name of the metal such as {@code truesilver}
 * @param tag name of the metal in the common tags such as {@code mythril}
 * @param ownItems items the liquid turns into unless a data pack names others
 * @param source resting liquid
 */
public record MoltenMetal(String id, String tag, Supplier<CastItems> ownItems, Supplier<? extends Fluid> source) {
    /**
     * Gives the items the liquid turns into.
     *
     * @return the items of the data map {@code cast_items}, the metal's own without an entry
     */
    public CastItems castItems() {
        CastItems items = source.get().builtInRegistryHolder().getData(ModCasting.CAST_ITEMS);
        return items == null ? ownItems.get() : items;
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
     * Tells whether the liquid was made by {@link MoltenMetals#create} and so looks and behaves like ours.
     *
     * @return false for a liquid that another mod made on its own
     */
    public boolean isMade() {
        return source.get() instanceof MoltenFluid;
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
