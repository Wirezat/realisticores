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
 */
public record MachineRun(State state, int progress, int total, Item tint, Item byproduct, Item seed, int crystals) {
    public static final MachineRun IDLE = new MachineRun(State.IDLE, 0, 0, Items.AIR, Items.AIR, Items.AIR, 0);

    /** Whether a machine works, waits for fuel in the middle of a run or has nothing to do. */
    public enum State {
        IDLE, RUNNING, PAUSED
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
                item(tag, "Tint"), item(tag, "Byproduct"), item(tag, "Seed"), tag.getInt("Crystals"));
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
