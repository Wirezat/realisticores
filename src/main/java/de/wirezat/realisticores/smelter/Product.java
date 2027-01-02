package de.wirezat.realisticores.smelter;

import de.wirezat.realisticores.casting.Melt;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/** What a run has made and what is still in the furnace: molten metal or a solid, until it has cooled down. */
final class Product {
    static final int PATIENCE = 20;
    private static final TagKey<Item> SLAG =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "slag"));

    private ItemStack stack = ItemStack.EMPTY;
    private Optional<Melt> melt = Optional.empty();
    private int amount;
    private int waited;
    private int cooled;
    private int duration;

    /**
     * Takes in what a run yields.
     *
     * @param made the stack of the recipe, may be empty
     * @param coolingTime ticks it needs to cool down; slag needs none
     */
    void set(ItemStack made, int coolingTime) {
        stack = made.copy();
        melt = SmelterRecipe.melt(stack);
        amount = melt.map(Melt::amount).orElse(0);
        waited = 0;
        cooled = 0;
        duration = stack.is(SLAG) ? 0 : coolingTime;
    }

    /** Leaves the place empty. */
    void clear() {
        set(ItemStack.EMPTY, 0);
    }

    /**
     * Tells whether nothing is left.
     *
     * @return true without a product
     */
    boolean isEmpty() {
        return stack.isEmpty();
    }

    /**
     * Tells whether the product has cooled down and waits for room in its slot.
     *
     * @return true if it is solid
     */
    boolean isCold() {
        return cooled >= duration;
    }

    /**
     * Gives what the run has made.
     *
     * @return the item of the recipe, air without a product
     */
    Item item() {
        return stack.getItem();
    }

    /**
     * Gives how long the product still has to cool.
     *
     * @return ticks until it is solid
     */
    int left() {
        return Math.max(0, duration - cooled);
    }

    /**
     * Gives how long the whole cooling takes.
     *
     * @return ticks, 0 for slag
     */
    int duration() {
        return duration;
    }

    /**
     * Gives the metal that can be drained.
     *
     * @return the liquid, empty for a solid
     */
    FluidStack liquid() {
        return amount == 0 ? FluidStack.EMPTY : new FluidStack(melt.orElseThrow().metal().source().get(), amount);
    }

    /**
     * Drains metal in steps of one nugget and lets the cooling start anew.
     *
     * @param most largest amount to drain in mB
     * @param simulate true to change nothing
     * @return drained amount in mB
     */
    int drain(int most, boolean simulate) {
        int taken = Math.min(most, amount) / Melt.NUGGET * Melt.NUGGET;
        if (!simulate && taken > 0) {
            amount -= taken;
            waited = 0;
            cooled = 0;
            if (amount == 0) {
                clear();
            }
        }
        return taken;
    }

    /**
     * Tells whether the product stays hot for now because it may still be drained.
     *
     * @param connected whether something that takes liquids is next to the furnace
     * @return true until nobody has drained anything for a while
     */
    boolean isWaiting(boolean connected) {
        return connected && amount > 0 && cooled == 0 && waited < PATIENCE;
    }

    /**
     * Cools the product for one tick.
     *
     * @param connected whether something that takes liquids is next to the furnace
     */
    void tick(boolean connected) {
        if (isWaiting(connected)) {
            waited++;
        } else if (!isCold()) {
            cooled++;
        }
    }

    /**
     * Gives the items the product turns into.
     *
     * @param connected whether something that takes liquids is next to the furnace
     * @return the stack of the recipe if nobody could drain it, nuggets otherwise
     */
    ItemStack solid(boolean connected) {
        return melt.filter(full -> connected || amount < full.amount())
                .map(full -> nuggets(new Melt(full.metal(), amount))).orElseGet(stack::copy);
    }

    /**
     * Gives the nuggets a rest of metal turns into.
     *
     * @param rest metal and amount
     * @return one nugget for each 10 mB
     */
    static ItemStack nuggets(Melt rest) {
        return new ItemStack(rest.metal().castItems().nugget(), rest.amount() / Melt.NUGGET);
    }

    /**
     * Writes the product into a tag.
     *
     * @param registries registry lookup
     * @return the tag
     */
    CompoundTag save(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        tag.put("Stack", stack.saveOptional(registries));
        tag.putInt("Amount", amount);
        tag.putInt("Waited", waited);
        tag.putInt("Cooled", cooled);
        tag.putInt("Duration", duration);
        return tag;
    }

    /**
     * Reads the product from a tag.
     *
     * @param tag the tag written by {@link #save}, may be empty
     * @param registries registry lookup
     */
    void load(CompoundTag tag, HolderLookup.Provider registries) {
        set(ItemStack.parseOptional(registries, tag.getCompound("Stack")), tag.getInt("Duration"));
        amount = Math.min(amount, tag.getInt("Amount"));
        waited = tag.getInt("Waited");
        cooled = tag.getInt("Cooled");
    }
}
