package de.wirezat.realisticores.casting;

import java.util.List;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.neoforged.neoforge.fluids.FluidStack;

/** Content of a tundish: up to one bucket of a single metal, or slag once it is clogged. */
public final class Basin {
    public static final int CAPACITY = 1000;
    private static final String METAL = "Metal";
    private static final String CLOGGED = "Clogged";

    private FluidStack metal = FluidStack.EMPTY;
    private boolean clogged;

    /**
     * Pours metal from a furnace into a row of basins: first to the same metal, then into empty ones. Metal that nobody
     * can take clogs the last basin that is still open.
     *
     * @param chain the basins, starting at the furnace
     * @param melt the metal
     * @param simulate true to change nothing
     * @return poured amount in mB
     */
    public static int pour(List<Basin> chain, FluidStack melt, boolean simulate) {
        List<Basin> open = chain.stream().takeWhile(basin -> !basin.clogged).toList();
        List<Basin> same = open.stream().filter(basin -> basin.holds(melt)).toList();
        int left = melt.getAmount();
        for (List<Basin> group : List.of(same, open.stream().filter(Basin::isEmpty).toList())) {
            for (Basin basin : group) {
                left -= basin.fill(melt.copyWithAmount(left), simulate);
            }
        }
        if (left < melt.getAmount() || !same.isEmpty() || open.isEmpty()) {
            return melt.getAmount() - left;
        }
        if (!simulate) {
            Basin last = open.getLast();
            last.clogged = true;
            last.metal.setAmount(Math.min(CAPACITY, last.amount() + melt.getAmount()));
        }
        return melt.getAmount();
    }

    /**
     * Gives the content.
     *
     * @return the metal, which is only a memory of it in a clogged basin
     */
    public FluidStack metal() {
        return metal;
    }

    /**
     * Gives how much is inside.
     *
     * @return amount in mB
     */
    public int amount() {
        return metal.getAmount();
    }

    /**
     * Tells whether nothing is inside.
     *
     * @return true without metal
     */
    public boolean isEmpty() {
        return metal.isEmpty();
    }

    /**
     * Tells whether the content has turned to slag.
     *
     * @return true if it is clogged
     */
    public boolean isClogged() {
        return clogged;
    }

    /**
     * Tells whether the basin holds a certain metal.
     *
     * @param melt the metal in any amount
     * @return true if it is the same one and still liquid
     */
    public boolean holds(FluidStack melt) {
        return !clogged && !isEmpty() && MoltenMetals.isSame(metal, melt);
    }

    /**
     * Gives the slag a clogged basin leaves behind.
     *
     * @return one for each ingot begun, 0 if the basin is not clogged
     */
    public int slag() {
        return clogged ? Math.ceilDiv(amount(), Melt.INGOT) : 0;
    }

    /**
     * Takes in metal without ever clogging.
     *
     * @param melt the metal
     * @param simulate true to change nothing
     * @return amount in mB that fits, 0 for a foreign metal
     */
    public int fill(FluidStack melt, boolean simulate) {
        if (clogged || !isEmpty() && !holds(melt)) {
            return 0;
        }
        int added = Math.min(melt.getAmount(), CAPACITY - amount());
        if (!simulate && added > 0) {
            metal = MoltenMetals.main(melt).copyWithAmount(amount() + added);
        }
        return added;
    }

    /**
     * Gives metal away.
     *
     * @param most largest amount in mB
     * @param simulate true to change nothing
     * @return the metal, empty if the basin is clogged
     */
    public FluidStack drain(int most, boolean simulate) {
        if (clogged || isEmpty()) {
            return FluidStack.EMPTY;
        }
        FluidStack drained = metal.copyWithAmount(Math.min(most, amount()));
        if (!simulate) {
            metal.shrink(drained.getAmount());
        }
        return drained;
    }

    /**
     * Hands one ingot of surplus metal on while the mold below is busy.
     *
     * @param next the next basin
     * @param needed amount in mB the running cast still needs
     * @return true if the next basin had the same metal, but not enough for an ingot, and got some
     */
    public boolean passOn(Basin next, int needed) {
        if (clogged || !next.holds(metal) || next.amount() >= Melt.INGOT || amount() - needed < Melt.INGOT) {
            return false;
        }
        next.fill(drain(Melt.INGOT, false), false);
        return true;
    }

    /**
     * Writes the content into a tag.
     *
     * @param tag the tag to add to
     * @param registries registry lookup
     */
    void save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.put(METAL, metal.saveOptional(registries));
        tag.putBoolean(CLOGGED, clogged);
    }

    /**
     * Reads the content from a tag.
     *
     * @param tag the tag written by {@link #save}
     * @param registries registry lookup
     */
    void load(CompoundTag tag, HolderLookup.Provider registries) {
        metal = MoltenMetals.main(FluidStack.parseOptional(registries, tag.getCompound(METAL)));
        clogged = tag.getBoolean(CLOGGED);
    }
}
