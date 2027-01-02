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
    private static final List<Form> FORMS = ModCasting.METALS.stream().flatMap(metal -> AMOUNTS.entrySet().stream()
            .map(form -> new Form(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c",
                    form.getKey() + metal.tag())), metal, form.getValue()))).toList();

    /**
     * Items a metal comes in.
     *
     * @param tag tag of the items
     * @param metal the metal
     * @param amount amount of one item in mB
     */
    private record Form(TagKey<Item> tag, MoltenMetal metal, int amount) {
    }

    /**
     * Gives what a stack is when molten, found by its common tags.
     *
     * @param stack the stack, may be empty
     * @return metal and amount of the whole stack, empty if it stays solid
     */
    public static Optional<Melt> of(ItemStack stack) {
        for (Form form : FORMS) {
            if (stack.is(form.tag())) {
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
