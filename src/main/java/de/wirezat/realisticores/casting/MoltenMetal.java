package de.wirezat.realisticores.casting;

import java.util.function.Supplier;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.material.FlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * A metal the furnaces give out as a liquid.
 *
 * @param id name of the metal such as {@code truesilver}
 * @param tag name of the metal in the common tags such as {@code mythril}
 * @param ownItems items the liquid turns into unless a data pack names others
 * @param type fluid type
 * @param source resting liquid
 * @param flowing running liquid
 * @param block the liquid in the world
 * @param bucket bucket full of it
 */
public record MoltenMetal(String id, String tag, Supplier<CastItems> ownItems, Supplier<? extends FluidType> type,
        Supplier<? extends FlowingFluid> source, Supplier<? extends FlowingFluid> flowing,
        Supplier<? extends LiquidBlock> block, Supplier<BucketItem> bucket) {
    /**
     * Gives the items the liquid turns into.
     *
     * @return the items of the data map {@code cast_items}, the mod's own without an entry
     */
    public CastItems castItems() {
        CastItems items = source.get().builtInRegistryHolder().getData(ModCasting.CAST_ITEMS);
        return items == null ? ownItems.get() : items;
    }
}
