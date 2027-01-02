package de.wirezat.realisticores.smelter;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.casting.Melt;
import de.wirezat.realisticores.casting.MoltenMetal;
import de.wirezat.realisticores.casting.MoltenMetals;
import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.neoforge.common.crafting.SizedIngredient;

/**
 * Melts ingots and equipment of the metals a furnace also wins from ore, unless a data pack names other furnaces. The
 * Phlegethon Forge also melts metals of other mods that no furnace makes.
 *
 * @param station the furnace
 * @param recipes recipes of the furnace
 * @param metals metals it melts and whether that takes a nether star
 */
public record Recycling(Station station, List<SmelterRecipe> recipes, Map<MoltenMetal, Boolean> metals) {
    private static final int LOAD = 4;
    private static final int TIME = 200;
    private static final Map<String, TagKey<Item>> EQUIPMENT = new ConcurrentHashMap<>();
    private static final Map<RecipeManager, Map<Station, Recycling>> CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());

    /**
     * Finds out what a furnace melts.
     *
     * @param station the furnace
     * @param all smelter recipes of every furnace
     * @param named gives the furnaces a data pack names for a metal, null without an entry
     * @return the metals of its products, those named for it and in the Phlegethon Forge those of other mods that no
     *         recipe makes
     */
    static Recycling of(Station station, Collection<SmelterRecipe> all, Function<MoltenMetal, MeltsIn> named) {
        List<SmelterRecipe> recipes = all.stream().filter(recipe -> recipe.station() == station).toList();
        Map<MoltenMetal, Boolean> metals = new LinkedHashMap<>();
        recipes.forEach(recipe -> products(recipe)
                .forEach(metal -> metals.merge(metal, recipe.star().needed(), Boolean::logicalAnd)));
        Set<MoltenMetal> made = all.stream().flatMap(Recycling::products).collect(Collectors.toSet());
        for (MoltenMetal metal : MoltenMetals.all()) {
            MeltsIn entry = named.apply(metal);
            if (entry != null) {
                metals.remove(metal);
                Optional.ofNullable(entry.stations().get(station)).ifPresent(star -> metals.put(metal, star));
            } else if (station == Station.PHLEGETHON_FORGE && !MoltenMetals.isOurs(metal) && !made.contains(metal)) {
                metals.put(metal, false);
            }
        }
        return new Recycling(station, recipes, metals);
    }

    /**
     * Finds the metals a recipe makes.
     *
     * @param recipe the recipe
     * @return metals of its result and its byproduct
     */
    private static Stream<MoltenMetal> products(SmelterRecipe recipe) {
        return Stream.of(recipe.result(), recipe.byproduct()).flatMap(made -> Melt.of(made).stream()).map(Melt::metal);
    }

    /**
     * Finds out what a furnace melts and remembers it until recipes, tags or data maps are loaded again.
     *
     * @param station the furnace
     * @param manager recipes of the world
     * @return the metals of its products
     */
    public static Recycling of(Station station, RecipeManager manager) {
        return CACHE.computeIfAbsent(manager, key -> {
            List<SmelterRecipe> all = key.getAllRecipesFor(ModSmelter.SMELTER_TYPE.get()).stream()
                    .map(RecipeHolder::value).toList();
            Map<Station, Recycling> found = new LinkedHashMap<>();
            for (Station each : Station.values()) {
                found.put(each, of(each, all,
                        metal -> metal.data(ModSmelter.MELTS_IN).orElse(null)));
            }
            return found;
        }).get(station);
    }

    /** Forgets what the furnaces melt. */
    public static void forget() {
        CACHE.clear();
    }

    /**
     * Gives the tag of the equipment that turns into one ingot of a metal.
     *
     * @param metal name of the metal in the common tags
     * @return the item tag
     */
    public static TagKey<Item> equipment(String metal) {
        return EQUIPMENT.computeIfAbsent(metal, name -> TagKey.create(Registries.ITEM,
                ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "equipment/" + name)));
    }

    /**
     * Gives the tag of the ingots of a metal.
     *
     * @param metal the metal
     * @return the common item tag
     */
    private static TagKey<Item> ingots(MoltenMetal metal) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/" + metal.tag()));
    }

    /**
     * Finds the metal of an ingot this furnace melts.
     *
     * @param stack the stack, may be empty
     * @return the metal, empty for anything else
     */
    private Optional<MoltenMetal> ingot(ItemStack stack) {
        return Melt.of(stack).filter(melt -> melt.amount() == Melt.INGOT * stack.getCount()).map(Melt::metal)
                .filter(metals::containsKey);
    }

    /**
     * Finds the metal of a piece of equipment this furnace melts.
     *
     * @param stack the stack, may be empty
     * @return the metal, empty for anything else
     */
    private Optional<MoltenMetal> equipment(ItemStack stack) {
        return metals.keySet().stream().filter(metal -> stack.is(equipment(metal.tag()))).findFirst();
    }

    /**
     * Tells whether an ingot this furnace melts is also part of one of its alloys, so the switch decides about it.
     *
     * @param stack the stack, may be empty
     * @return true if it waits for the other ingredient while the furnace mixes
     */
    private boolean isForAlloy(ItemStack stack) {
        return ingot(stack).isPresent() && recipes.stream().anyMatch(recipe -> recipe.primary().ingredient().test(stack)
                || recipe.secondary().map(second -> second.ingredient().test(stack)).orElse(false));
    }

    /**
     * Tells whether the first input slot takes an item to melt it.
     *
     * @param stack the stack
     * @param smelts true if the switch is on Smelt, false on Mix
     * @return true for equipment and for ingots that do not wait for an alloy
     */
    boolean takes(ItemStack stack, boolean smelts) {
        return equipment(stack).isPresent() || ingot(stack).isPresent() && (smelts || !isForAlloy(stack));
    }

    /**
     * Tells whether a recipe uses up ingots that the switch on Smelt melts instead.
     *
     * @param recipe a recipe that matches the input
     * @param input content of the furnace
     * @return true if it is off as long as the switch is on Smelt
     */
    boolean isAlloy(SmelterRecipe recipe, SmelterInput input) {
        return !recipe.takes(input.molten()) && ingot(input.primary()).isPresent()
                || recipe.secondary().isPresent() && ingot(input.secondary()).isPresent();
    }

    /**
     * Finds what of the input melts down.
     *
     * @param input content of the furnace
     * @param smelts true if the switch is on Smelt, false on Mix
     * @return the run for one piece of equipment or up to four ingots, empty if nothing melts
     */
    Optional<SmelterRecipe> find(SmelterInput input, boolean smelts) {
        return Stream.of(input.primary(), input.secondary())
                .filter(stack -> !stack.isEmpty() && takes(stack, smelts))
                .flatMap(stack -> run(stack).stream())
                .filter(run -> input.netherStar() || !run.star().needed()).findFirst();
    }

    /**
     * Gives the run that melts a stack.
     *
     * @param stack ingots or equipment
     * @return the run
     */
    private Optional<SmelterRecipe> run(ItemStack stack) {
        int ingots = Math.min(LOAD, stack.getCount());
        return ingot(stack)
                .map(metal -> run(metal, SizedIngredient.of(stack.getItem(), ingots),
                        new ItemStack(stack.getItem(), ingots)))
                .or(() -> equipment(stack).map(metal -> run(metal, SizedIngredient.of(stack.getItem(), 1),
                        new ItemStack(metal.castItems().ingot()))));
    }

    /**
     * Builds a run as if it were a recipe.
     *
     * @param metal the metal
     * @param melted what melts down
     * @param ingots what comes out
     * @return the run
     */
    private SmelterRecipe run(MoltenMetal metal, SizedIngredient melted, ItemStack ingots) {
        return new SmelterRecipe(station, melted, Optional.empty(), ingots, ItemStack.EMPTY, TIME,
                new StarRule(metals.get(metal), Optional.empty()));
    }

    /**
     * Lists everything that melts down, for recipe viewers.
     *
     * @return runs by name, two per metal at most
     */
    public Map<String, SmelterRecipe> all() {
        Map<String, SmelterRecipe> runs = new LinkedHashMap<>();
        for (MoltenMetal metal : metals.keySet()) {
            ItemStack ingot = new ItemStack(metal.castItems().ingot());
            add(runs, metal.tag() + "_ingot", metal, ingots(metal), ingot.copyWithCount(LOAD));
            add(runs, metal.tag() + "_equipment", metal, equipment(metal.tag()), ingot);
        }
        return runs;
    }

    /**
     * Adds the run that melts the items of a tag, unless the tag is empty.
     *
     * @param runs target
     * @param name name of the run
     * @param metal the metal
     * @param tag what melts down
     * @param ingots what comes out, as many as go in
     */
    private void add(Map<String, SmelterRecipe> runs, String name, MoltenMetal metal, TagKey<Item> tag,
            ItemStack ingots) {
        if (BuiltInRegistries.ITEM.getTag(tag).filter(items -> items.size() > 0).isPresent()) {
            runs.put(name, run(metal, SizedIngredient.of(tag, ingots.getCount()), ingots));
        }
    }
}
