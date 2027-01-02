package de.wirezat.realisticores.casting;

import com.mojang.logging.LogUtils;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.metal.Metal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidStack;
import org.slf4j.Logger;

/**
 * Every metal the furnaces, the tundish and the molds know. A metal is a name in the common tags: all liquids tagged
 * {@code c:molten_<name>} belong to it, and so do the liquids made here.
 */
public final class MoltenMetals {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String MOLTEN = "molten_";
    static final Set<Metal> SOLID =
            Set.of(Metal.TUNGSTEN, Metal.MOLYBDENUM, Metal.MANGANESE, Metal.CHROMIUM, Metal.ARSENIC);
    private static final Set<String> SOLID_NAMES = Stream.concat(SOLID.stream().map(Metal::tag),
            Stream.of("netherite", "unobtainium")).collect(Collectors.toUnmodifiableSet());
    private static volatile List<MoltenMetal> made = List.of();
    private static volatile List<MoltenMetal> all = List.of();
    private static volatile boolean closed;

    private MoltenMetals() {
    }

    /**
     * Makes a liquid {@code <modId>:molten_<name>} for a metal, whose items come from the common tags.
     *
     * @param modBus event bus of the other mod
     * @param modId namespace of the other mod
     * @param name name of the metal, also in the common tags
     * @return the metal
     */
    public static MoltenMetal create(IEventBus modBus, String modId, String name) {
        return create(modBus, modId, name, name, () -> tagged(name, modId));
    }

    /**
     * Makes a liquid {@code <modId>:molten_<id>} for a metal, its block and its bucket, which look and behave like
     * ours. Names, models and the fluid tag {@code c:molten_<tag>} come from the other mod, which calls this in its
     * constructor.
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
        if (closed) {
            throw new IllegalStateException("Molten metal " + id + " must be created in the mod constructor");
        }
        MoltenRegister register = new MoltenRegister(modId);
        MoltenMetal metal = register.metal(id, tag, items);
        join(metal);
        register.register(modBus);
        return metal;
    }

    /**
     * Adds a metal with a liquid made for it.
     *
     * @param metal the metal
     */
    static synchronized void join(MoltenMetal metal) {
        made = Stream.concat(made.stream(), Stream.of(metal)).toList();
        all = made;
    }

    /** Refuses every further liquid. */
    static void close() {
        closed = true;
    }

    /**
     * Lists the liquids made here, each as a metal of its own.
     *
     * @return an immutable list, ours first
     */
    public static List<MoltenMetal> made() {
        return made;
    }

    /** Looks for the metals again, after the tags have changed. */
    public static synchronized void find() {
        all = find(made);
    }

    /**
     * Joins the liquids made here and the tagged ones to metals. One without an ingot is left out.
     *
     * @param made metals with the liquids made here
     * @return the metals, those with a made liquid first
     */
    static List<MoltenMetal> find(Collection<MoltenMetal> made) {
        Map<Fluid, String> names = new HashMap<>();
        made.stream().filter(metal -> !SOLID_NAMES.contains(metal.tag()))
                .forEach(metal -> names.putIfAbsent(metal.source().get(), metal.tag()));
        Set<String> order = new LinkedHashSet<>(made.stream().map(MoltenMetal::tag)
                .filter(name -> !SOLID_NAMES.contains(name)).toList());
        taggedLiquids().forEach((name, liquids) -> {
            if (!order.contains(name) && tagged("ingots/", name, "").isEmpty()) {
                return;
            }
            order.add(name);
            for (Fluid liquid : liquids) {
                String other = names.putIfAbsent(liquid, name);
                if (other != null && !other.equals(name)) {
                    LOGGER.warn("{} is tagged as molten {} but already belongs to {}", key(liquid), name, other);
                }
            }
        });
        List<MoltenMetal> found = new ArrayList<>();
        for (String name : order) {
            List<Fluid> liquids = names.entrySet().stream().filter(entry -> entry.getValue().equals(name))
                    .map(Map.Entry::getKey).sorted(Comparator.comparing(MoltenMetals::key)).toList();
            Optional<MoltenMetal> own = made.stream().filter(metal -> metal.tag().equals(name))
                    .min(Comparator.comparing((MoltenMetal metal) -> !isOurs(metal))
                            .thenComparing(metal -> key(metal.source().get())));
            if (own.isPresent() || !liquids.isEmpty()) {
                MoltenMetal main = own.orElseGet(() -> foreign(name, liquids.getFirst()));
                CastItems items = main.ownItems().get();
                if (items.ingot() != Items.AIR) {
                    found.add(new MoltenMetal(main.id(), name, () -> items, main.source(),
                            liquids.stream().filter(liquid -> liquid != main.source().get()).toList()));
                } else if (own.isPresent()) {
                    LOGGER.warn("Molten metal {} is left out, it has no ingot", main.id());
                }
            }
        }
        return List.copyOf(found);
    }

    /**
     * Collects the resting liquids with a tag of a metal that may melt.
     *
     * @return liquids by name of the metal, both in alphabetical order
     */
    private static Map<String, List<Fluid>> taggedLiquids() {
        Map<String, List<Fluid>> found = new TreeMap<>();
        BuiltInRegistries.FLUID.getTags().forEach(entry -> {
            ResourceLocation tag = entry.getFirst().location();
            String name = tag.getPath().substring(tag.getPath().startsWith(MOLTEN) ? MOLTEN.length() : 0);
            if (tag.getNamespace().equals("c") && tag.getPath().startsWith(MOLTEN) && !SOLID_NAMES.contains(name)) {
                found.put(name, entry.getSecond().stream().filter(holder -> holder.is(entry.getFirst()))
                        .map(holder -> holder.value())
                        .filter(liquid -> liquid.isSource(liquid.defaultFluidState()))
                        .sorted(Comparator.comparing(MoltenMetals::key)).toList());
            }
        });
        return found;
    }

    /**
     * Describes a metal that only has liquids of other mods.
     *
     * @param name name of the metal in the common tags
     * @param liquid its main liquid
     * @return the metal
     */
    private static MoltenMetal foreign(String name, Fluid liquid) {
        return new MoltenMetal(name, name,
                () -> tagged(name, BuiltInRegistries.FLUID.getKey(liquid).getNamespace()), () -> liquid);
    }

    /**
     * Finds the items of a metal by the common tags.
     *
     * @param name name of the metal in the common tags
     * @param modId mod whose items go first
     * @return the items, with air as the ingot if there is none
     */
    private static CastItems tagged(String name, String modId) {
        return new CastItems(tagged("nuggets/", name, modId), tagged("ingots/", name, modId).orElse(Items.AIR),
                tagged("storage_blocks/", name, modId));
    }

    /**
     * Finds the item of a metal in one form.
     *
     * @param form start of the tag
     * @param name name of the metal in the common tags
     * @param modId mod whose items go first
     * @return the first item in alphabetical order, empty if the tag has none
     */
    private static Optional<Item> tagged(String form, String name, String modId) {
        TagKey<Item> tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", form + name));
        return BuiltInRegistries.ITEM.getTag(tag).stream().flatMap(HolderSet::stream)
                .filter(holder -> holder.is(tag)).map(holder -> holder.value())
                .min(Comparator.comparing((Item item) ->
                                !BuiltInRegistries.ITEM.getKey(item).getNamespace().equals(modId))
                        .thenComparing(item -> BuiltInRegistries.ITEM.getKey(item).toString()));
    }

    /**
     * Gives the id of a liquid.
     *
     * @param liquid the liquid
     * @return namespace and path
     */
    private static String key(Fluid liquid) {
        return BuiltInRegistries.FLUID.getKey(liquid).toString();
    }

    /**
     * Tells whether the main liquid of a metal is from this mod.
     *
     * @param metal the metal
     * @return true for ours
     */
    public static boolean isOurs(MoltenMetal metal) {
        return BuiltInRegistries.FLUID.getKey(metal.source().get()).getNamespace().equals(RealisticOres.MOD_ID);
    }

    /**
     * Lists the metals, ours first. It is a new list whenever the tags have changed.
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
        return all.stream().filter(metal -> metal.has(fluid)).findFirst();
    }

    /**
     * Turns a liquid into the main liquid of its metal.
     *
     * @param melt the liquid, may be empty
     * @return the same amount of the main liquid, or the stack itself if it is that already or no metal
     */
    public static FluidStack main(FluidStack melt) {
        return of(melt.getFluid()).map(metal -> metal.source().get()).filter(fluid -> fluid != melt.getFluid())
                .map(fluid -> new FluidStack(fluid, melt.getAmount())).orElse(melt);
    }

    /**
     * Tells whether two liquids are the same metal.
     *
     * @param one a liquid
     * @param other another liquid
     * @return true if they are equal or have the same main liquid
     */
    static boolean isSame(FluidStack one, FluidStack other) {
        return FluidStack.isSameFluidSameComponents(one, other)
                || FluidStack.isSameFluidSameComponents(main(one), main(other));
    }
}
