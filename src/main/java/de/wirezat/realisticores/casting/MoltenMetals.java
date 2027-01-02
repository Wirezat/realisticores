package de.wirezat.realisticores.casting;

import com.mojang.logging.LogUtils;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.IEventBus;
import org.slf4j.Logger;

/**
 * Every metal the furnaces, the tundish and the molds know. Other mods add theirs in their constructor and need a
 * dependency on this mod with the ordering {@code AFTER}.
 */
public final class MoltenMetals {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static volatile List<MoltenMetal> all = List.of();
    private static volatile boolean closed;

    private MoltenMetals() {
    }

    /**
     * Adds a metal with a new liquid {@code <modId>:molten_<id>}, its block and its bucket, which look and behave like
     * ours. Names, models and the fluid tag {@code c:molten_<tag>} come from the other mod.
     *
     * @param modBus event bus of the other mod
     * @param modId namespace of the other mod
     * @param id name of the metal
     * @param tag name of the metal in the common tags
     * @param items items it turns into, read after everything is registered
     * @return the metal
     */
    public static MoltenMetal create(IEventBus modBus, String modId, String id, String tag,
            Supplier<CastItems> items) {
        MoltenRegister register = new MoltenRegister(modId);
        MoltenMetal metal = register.metal(id, tag, items);
        addOpen(metal);
        register.register(modBus);
        return metal;
    }

    /**
     * Adds a metal whose liquid another mod has already made. The liquid keeps its look, behaviour and bucket.
     *
     * @param id name of the metal
     * @param tag name of the metal in the common tags
     * @param items items it turns into, read after everything is registered
     * @param source resting liquid, read after everything is registered
     * @return the metal
     */
    public static MoltenMetal add(String id, String tag, Supplier<CastItems> items, Supplier<? extends Fluid> source) {
        MoltenMetal metal = new MoltenMetal(id, tag, items, source);
        addOpen(metal);
        return metal;
    }

    /**
     * Adds a metal unless the game has gone past that point.
     *
     * @param metal the metal
     */
    private static void addOpen(MoltenMetal metal) {
        if (closed) {
            throw new IllegalStateException("Molten metal " + metal.id() + " must be added in the mod constructor");
        }
        join(metal);
    }

    /**
     * Adds a metal.
     *
     * @param metal the metal, whose name in the common tags must be new
     */
    static synchronized void join(MoltenMetal metal) {
        all.stream().filter(other -> other.tag().equals(metal.tag())).findFirst().ifPresent(other -> {
            throw new IllegalArgumentException("Molten metals " + other.id() + " and " + metal.id()
                    + " share the common tag name " + metal.tag());
        });
        all = Stream.concat(all.stream(), Stream.of(metal)).toList();
    }

    /** Refuses every further metal and leaves out those whose ingot or liquid does not exist. */
    static synchronized void close() {
        closed = true;
        all = all.stream().filter(MoltenMetals::exists).toList();
    }

    /**
     * Tells whether ingot and liquid of a metal are registered and warns if not.
     *
     * @param metal the metal
     * @return false if one of them is missing
     */
    static boolean exists(MoltenMetal metal) {
        boolean found = metal.ownItems().get().ingot() != Items.AIR && metal.source().get() != Fluids.EMPTY;
        if (!found) {
            LOGGER.warn("Molten metal {} is left out, its ingot or its liquid does not exist", metal.id());
        }
        return found;
    }

    /**
     * Lists the metals, ours first. The list is complete after the common setup.
     *
     * @return an immutable list
     */
    public static List<MoltenMetal> all() {
        return all;
    }

    /**
     * Finds the metal of a liquid.
     *
     * @param fluid resting liquid
     * @return the metal, empty for any other liquid
     */
    public static Optional<MoltenMetal> of(Fluid fluid) {
        return all.stream().filter(metal -> metal.source().get() == fluid).findFirst();
    }
}
