package de.wirezat.realisticores.casting;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * An amount of molten metal.
 *
 * @param metal the metal
 * @param amount amount in mB
 */
public record Melt(MoltenMetal metal, int amount) {
    public static final int NUGGET = 10;
    public static final int INGOT = 90;
    public static final int BLOCK = 810;
    private static final Map<String, Integer> AMOUNTS =
            Map.of("nuggets/", NUGGET, "ingots/", INGOT, "storage_blocks/", BLOCK);
    private static volatile Forms forms = new Forms(List.of(), List.of());

    /**
     * Items a metal comes in.
     *
     * @param tag tag of the items
     * @param metal the metal
     * @param amount amount of one item in mB
     */
    private record Form(TagKey<Item> tag, MoltenMetal metal, int amount) {
        /**
         * Tells whether the metal comes in this form.
         *
         * @return false for the nuggets or blocks of a metal that names none
         */
        private boolean exists() {
            CastItems items = metal.castItems();
            return amount == INGOT || (amount == NUGGET ? items.nugget() : items.block()).isPresent();
        }
    }

    /**
     * Forms of all metals.
     *
     * @param metals the metals they were made for
     * @param list every form of every metal
     */
    private record Forms(List<MoltenMetal> metals, List<Form> list) {
        /**
         * Collects the forms.
         *
         * @param metals the metals
         * @return nugget, ingot and block of each metal
         */
        private static Forms of(List<MoltenMetal> metals) {
            return new Forms(metals, metals.stream().flatMap(metal -> AMOUNTS.entrySet().stream()
                    .map(form -> new Form(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c",
                            form.getKey() + metal.tag())), metal, form.getValue()))).toList());
        }
    }

    /**
     * Gives what a stack is when molten, found by its common tags.
     *
     * @param stack the stack, may be empty
     * @return metal and amount of the whole stack, empty if it stays solid
     */
    public static Optional<Melt> of(ItemStack stack) {
        Forms current = forms;
        if (current.metals() != MoltenMetals.all()) {
            current = Forms.of(MoltenMetals.all());
            forms = current;
        }
        for (Form form : current.list()) {
            if (stack.is(form.tag()) && form.exists()) {
                return Optional.of(new Melt(form.metal(), form.amount() * stack.getCount()));
            }
        }
        return Optional.empty();
    }

    /**
     * Gives the melt as a liquid.
     *
     * @return the resting liquid
     */
    public FluidStack liquid() {
        return new FluidStack(metal.source().get(), amount);
    }
}
