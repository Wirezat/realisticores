package de.wirezat.realisticores.machine;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * What a machine is doing, as the client has to know it to show the machine at work.
 *
 * @param state whether the machine works
 * @param progress ticks the run has taken so far
 * @param total ticks the run needs
 * @param tint item whose colour the glow has: the result of a smelter, the catalyst of the press
 * @param byproduct second result of a smelter, air without one
 * @param seed seed crystal at work in the press, air without one
 * @param crystals number of crystals the run yields, 0 in a smelter
 * @param primary item in the first input slot of a running smelter or the material of a running press, air otherwise
 * @param secondary item the recipe takes from the second input slot, air without one
 * @param star whether a nether star is in the machine
 * @param powered whether the block has a redstone signal
 */
public record MachineRun(State state, int progress, int total, Item tint, Item byproduct, Item seed, int crystals,
        Item primary, Item secondary, boolean star, boolean powered) {
    public static final MachineRun IDLE = new MachineRun(State.IDLE, 0, 0, Items.AIR, Items.AIR, Items.AIR, 0);

    /** Whether a machine works, waits for fuel in the middle of a run, lets its products cool or has nothing to do. */
    public enum State {
        IDLE, RUNNING, PAUSED, COOLING
    }

    /**
     * Describes a run without inputs, star and redstone signal.
     *
     * @param state whether the machine works
     * @param progress ticks the run has taken so far
     * @param total ticks the run needs
     * @param tint item whose colour the glow has
     * @param byproduct second result of a smelter, air without one
     * @param seed seed crystal at work in the press, air without one
     * @param crystals number of crystals the run yields, 0 in a smelter
     */
    public MachineRun(State state, int progress, int total, Item tint, Item byproduct, Item seed, int crystals) {
        this(state, progress, total, tint, byproduct, seed, crystals, Items.AIR, Items.AIR, false, false);
    }

    /**
     * Changes the inputs.
     *
     * @param primary item in the first input slot
     * @param secondary item the recipe takes from the second input slot, air without one
     * @return the changed run
     */
    public MachineRun withInputs(Item primary, Item secondary) {
        return new MachineRun(state, progress, total, tint, byproduct, seed, crystals, primary, secondary, star,
                powered);
    }

    /**
     * Changes whether there is a star.
     *
     * @param star whether a nether star is in the machine
     * @return the changed run
     */
    public MachineRun withStar(boolean star) {
        return new MachineRun(state, progress, total, tint, byproduct, seed, crystals, primary, secondary, star,
                powered);
    }

    /**
     * Changes the redstone signal.
     *
     * @param powered whether the block has a redstone signal
     * @return the changed run
     */
    public MachineRun withPowered(boolean powered) {
        return new MachineRun(state, progress, total, tint, byproduct, seed, crystals, primary, secondary, star,
                powered);
    }

    /**
     * Changes the time.
     *
     * @param progress ticks the run has taken so far
     * @param total ticks the run needs
     * @return the changed run
     */
    public MachineRun at(int progress, int total) {
        return new MachineRun(state, progress, total, tint, byproduct, seed, crystals, primary, secondary, star,
                powered);
    }

    /**
     * Lets the products cool.
     *
     * @param progress ticks the cooling has taken so far
     * @param total ticks the cooling takes, 0 as long as it has not begun
     * @return the changed run
     */
    public MachineRun cooling(int progress, int total) {
        return new MachineRun(State.COOLING, progress, total, tint, byproduct, seed, crystals, primary, secondary,
                star, powered);
    }

    /**
     * Gives the state of a machine.
     *
     * @param canWork true if a recipe matches and its results fit
     * @param lit true while fuel burns
     * @param progress ticks the run has taken so far
     * @return the state
     */
    public static State state(boolean canWork, boolean lit, int progress) {
        if (!canWork) {
            return State.IDLE;
        }
        if (lit) {
            return State.RUNNING;
        }
        return progress > 0 ? State.PAUSED : State.IDLE;
    }

    /**
     * Writes the run into a tag.
     *
     * @return the tag
     */
    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putByte("State", (byte) state.ordinal());
        tag.putInt("Progress", progress);
        tag.putInt("Total", total);
        putItem(tag, "Tint", tint);
        putItem(tag, "Byproduct", byproduct);
        putItem(tag, "Seed", seed);
        tag.putInt("Crystals", crystals);
        putItem(tag, "Primary", primary);
        putItem(tag, "Secondary", secondary);
        tag.putBoolean("Star", star);
        tag.putBoolean("Powered", powered);
        return tag;
    }

    /**
     * Reads a run from a tag.
     *
     * @param tag the tag written by {@link #save()}
     * @return the run, idle if the tag is empty
     */
    public static MachineRun load(CompoundTag tag) {
        return new MachineRun(State.values()[tag.getByte("State")], tag.getInt("Progress"), tag.getInt("Total"),
                item(tag, "Tint"), item(tag, "Byproduct"), item(tag, "Seed"), tag.getInt("Crystals"),
                item(tag, "Primary"), item(tag, "Secondary"), tag.getBoolean("Star"), tag.getBoolean("Powered"));
    }

    /**
     * Writes an item into a tag by its id.
     *
     * @param tag the tag
     * @param key key in the tag
     * @param item the item
     */
    public static void putItem(CompoundTag tag, String key, Item item) {
        tag.putString(key, BuiltInRegistries.ITEM.getKey(item).toString());
    }

    /**
     * Reads an item from a tag.
     *
     * @param tag the tag
     * @param key key in the tag
     * @return the item, air if the key is missing or the item unknown
     */
    public static Item item(CompoundTag tag, String key) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(tag.getString(key)));
    }
}
