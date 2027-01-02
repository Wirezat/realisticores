package de.wirezat.realisticores.casting;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.fluids.FluidStack;
import org.jetbrains.annotations.Nullable;

/** Content of a mold: the metal that runs in, the finished cast or an empty bucket that waits for metal. */
public final class Cast {
    private static final int PARTS = 4;
    private static final int SPEED = 9;
    private static final int SPEED_BESIDE_WATER = 12;
    private static final String METAL = "Metal";
    private static final String DONE = "Done";
    private static final String ITEM = "Item";
    private static final String REST = "Rest";
    private static final String STALLED = "Stalled";

    private final Mold mold;
    private FluidStack metal = FluidStack.EMPTY;
    private int done;
    private ItemStack item = ItemStack.EMPTY;
    private FluidStack rest = FluidStack.EMPTY;
    private boolean stalled;

    /**
     * Creates an empty mold.
     *
     * @param mold what it casts
     */
    Cast(Mold mold) {
        this.mold = mold;
    }

    /**
     * Casts for one tick. The cast is lost without the metal it has begun with, and if no mod
     * knows that metal any more.
     *
     * @param basin the tundish above, null without one
     * @param water whether water cools the mold
     * @return metal that ran out of the basin in mB
     */
    int tick(@Nullable Basin basin, boolean water) {
        stalled = false;
        if (basin == null || basin.isClogged() || isCasting() && (MoltenMetals.of(metal.getFluid()).isEmpty()
                || !basin.isEmpty() && !basin.holds(metal))) {
            metal = FluidStack.EMPTY;
            return 0;
        }
        if (isCasting() && !MoltenMetals.of(metal.getFluid()).filter(mold::casts).isPresent()) {
            stalled = true;
            return 0;
        }
        if (!isCasting()) {
            int amount = isFinished() || mold == Mold.BUCKET && item.isEmpty() ? 0
                    : MoltenMetals.of(basin.metal().getFluid()).filter(mold::casts)
                            .map(molten -> mold.take(basin.amount(), rest(basin.metal()))).orElse(0);
            if (amount == 0) {
                return 0;
            }
            metal = basin.metal().copyWithAmount(amount);
            done = 0;
        }
        int now = after(water);
        int drawn = now / PARTS - done / PARTS;
        if (basin.amount() < drawn) {
            stalled = true;
            return 0;
        }
        basin.drain(drawn, false);
        done = now;
        if (done == metal.getAmount() * PARTS) {
            int used = metal.getAmount() + rest(metal);
            item = mold.result(MoltenMetals.of(metal.getFluid()).orElseThrow(), used);
            rest = metal.copyWithAmount(used % Melt.NUGGET);
            metal = FluidStack.EMPTY;
        }
        return drawn;
    }

    /**
     * Gives what the last cast has left because it was too little for a nugget.
     *
     * @param melt the metal of the next cast
     * @return amount in mB, 0 if it was another metal
     */
    private int rest(FluidStack melt) {
        return MoltenMetals.isSame(rest, melt) ? rest.getAmount() : 0;
    }

    /**
     * Tells whether the cast waits for metal the tundish no longer has or for an item a data pack has taken away.
     *
     * @return true until it goes on
     */
    boolean isStalled() {
        return stalled;
    }

    /**
     * Lets the picture of the cast run on until the server reports the next change.
     *
     * @param water whether water cools the mold
     */
    void fillUp(boolean water) {
        if (!stalled) {
            done = after(water);
        }
    }

    /**
     * Gives how long a cast takes.
     *
     * @param amount metal of the cast in mB
     * @param water whether water cools the mold
     * @return time in ticks
     */
    static int time(int amount, boolean water) {
        return Math.ceilDiv(amount * PARTS, water ? SPEED_BESIDE_WATER : SPEED);
    }

    /**
     * Gives how far the cast is after another tick.
     *
     * @param water whether water cools the mold
     * @return quarters of a mB that have run in
     */
    private int after(boolean water) {
        return Math.min(metal.getAmount() * PARTS, done + (water ? SPEED_BESIDE_WATER : SPEED));
    }

    /**
     * Tells whether metal runs in.
     *
     * @return true during a cast
     */
    public boolean isCasting() {
        return !metal.isEmpty();
    }

    /**
     * Tells whether a finished cast lies in the mold.
     *
     * @return true until it is taken out
     */
    public boolean isFinished() {
        return !item.isEmpty() && !item.is(Items.BUCKET);
    }

    /**
     * Tells whether the mold cannot begin a cast.
     *
     * @return true during a cast and until it is taken out
     */
    boolean isBusy() {
        return isCasting() || isFinished();
    }

    /**
     * Gives what the running cast still needs.
     *
     * @return amount in mB, 0 without a cast
     */
    int needed() {
        return isCasting() ? metal.getAmount() - done / PARTS : 0;
    }

    /**
     * Gives the metal that runs in.
     *
     * @return the metal, empty without a cast
     */
    public FluidStack metal() {
        return metal;
    }

    /**
     * Gives how full the mold is.
     *
     * @return share from 0 to 1 of the running cast
     */
    public float share() {
        return isCasting() ? (float) done / (metal.getAmount() * PARTS) : 0;
    }

    /**
     * Gives the item in the mold.
     *
     * @return the finished cast, an empty bucket or nothing
     */
    public ItemStack item() {
        return item;
    }

    /**
     * Puts an empty bucket into the bucket mold.
     *
     * @param stack items to take one from
     * @param simulate true to change nothing
     * @return true if the mold takes one
     */
    boolean insert(ItemStack stack, boolean simulate) {
        boolean fits = mold == Mold.BUCKET && item.isEmpty() && stack.is(Items.BUCKET);
        if (fits && !simulate) {
            item = new ItemStack(Items.BUCKET);
        }
        return fits;
    }

    /**
     * Takes out the finished cast.
     *
     * @param most largest number of items
     * @param simulate true to change nothing
     * @return the items, empty as long as it is not finished
     */
    ItemStack extract(int most, boolean simulate) {
        if (!isFinished()) {
            return ItemStack.EMPTY;
        }
        return simulate ? item.copyWithCount(Math.min(most, item.getCount())) : item.split(most);
    }

    /**
     * Takes out whatever no metal runs into.
     *
     * @return the finished cast or the empty bucket, empty during a cast
     */
    ItemStack takeOut() {
        return isCasting() ? ItemStack.EMPTY : item.split(item.getCount());
    }

    /**
     * Writes the content into a tag.
     *
     * @param tag the tag to add to
     * @param registries registry lookup
     */
    void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(METAL, metal.saveOptional(registries));
        tag.putInt(DONE, done);
        tag.put(ITEM, item.saveOptional(registries));
        tag.put(REST, rest.saveOptional(registries));
        tag.putBoolean(STALLED, stalled);
    }

    /**
     * Reads the content from a tag.
     *
     * @param tag the tag written by {@link #save}
     * @param registries registry lookup
     */
    void load(CompoundTag tag, HolderLookup.Provider registries) {
        metal = MoltenMetals.main(FluidStack.parseOptional(registries, tag.getCompound(METAL)));
        done = tag.getInt(DONE);
        item = ItemStack.parseOptional(registries, tag.getCompound(ITEM));
        rest = MoltenMetals.main(FluidStack.parseOptional(registries, tag.getCompound(REST)));
        stalled = tag.getBoolean(STALLED);
    }
}
