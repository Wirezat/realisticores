package de.wirezat.realisticores.smelter;

import de.wirezat.realisticores.casting.Melt;
import de.wirezat.realisticores.casting.MoltenMetals;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;

/** What a run has made and what is still in the furnace: molten metal or a solid, until it has cooled down. */
final class Product {
    static final int PATIENCE = 20;
    private static final TagKey<Item> SLAG =
            TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "slag"));

    private final Map<Fluid, Integer> rests;
    private ItemStack stack = ItemStack.EMPTY;
    private Optional<Melt> melt = Optional.empty();
    private int amount;
    private int waited;
    private int cooled;
    private int duration;

    /**
     * Creates an empty place.
     *
     * @param rests what runs have left because it was too little for an item, in mB; shared by all places of a furnace
     */
    Product(Map<Fluid, Integer> rests) {
        this.rests = rests;
    }

    /**
     * Takes in what a run yields and adds what earlier runs have left of the same metal.
     *
     * @param made the stack of the recipe, may be empty
     * @param coolingTime ticks it needs to cool down; slag needs none
     */
    void set(ItemStack made, int coolingTime) {
        stack = made.copy();
        melt = SmelterRecipe.melt(stack);
        amount = melt.map(full -> full.amount()
                + Objects.requireNonNullElse(rests.remove(full.metal().source().get()), 0)).orElse(0);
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
     * Drains everything or, if that is too much, steps of one nugget, or of one ingot if the metal has no nugget.
     *
     * @param most largest amount to drain in mB
     * @param simulate true to change nothing
     * @return drained amount in mB
     */
    int drain(int most, boolean simulate) {
        int step = melt.map(full -> full.metal().step()).orElse(Melt.NUGGET);
        int taken = most >= amount ? amount : most / step * step;
        if (!simulate) {
            remove(taken);
        }
        return taken;
    }

    /**
     * Removes metal that has run out and lets the cooling start anew.
     *
     * @param taken amount in mB
     */
    void remove(int taken) {
        if (taken > 0) {
            amount = Math.max(0, amount - taken);
            waited = 0;
            cooled = 0;
            if (amount == 0) {
                clear();
            }
        }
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
     * @return the stack of the recipe if nobody could drain it, nuggets or ingots otherwise
     */
    ItemStack solid(boolean connected) {
        return melt.filter(full -> connected || amount < full.amount())
                .map(full -> full.metal().cooled(amount)).orElseGet(stack::copy);
    }

    /**
     * Leaves the place empty after the items were taken and keeps what was too little for another one.
     *
     * @param connected whether something that takes liquids is next to the furnace
     */
    void settle(boolean connected) {
        melt.ifPresent(full -> {
            int used = connected || amount < full.amount()
                    ? amount / full.metal().step() * full.metal().step() : full.amount();
            if (amount > used) {
                rests.merge(full.metal().source().get(), amount - used, Integer::sum);
            }
        });
        clear();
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
        melt.ifPresent(full -> tag.put("Liquid", full.liquid().save(registries)));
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
        FluidStack liquid = FluidStack.parseOptional(registries, tag.getCompound("Liquid"));
        melt = tag.getInt("Amount") == 0 ? Optional.empty() : MoltenMetals.of(liquid.getFluid())
                .map(metal -> new Melt(metal, liquid.getAmount())).or(() -> melt);
        amount = melt.isPresent() ? tag.getInt("Amount") : 0;
        if (melt.isEmpty() && tag.getInt("Amount") > 0) {
            int full = Math.max(1, tag.getCompound("Liquid").getInt("amount"));
            stack.setCount(Math.min(stack.getCount(), stack.getCount() * tag.getInt("Amount") / full));
        }
        waited = tag.getInt("Waited");
        cooled = tag.getInt("Cooled");
    }
}
