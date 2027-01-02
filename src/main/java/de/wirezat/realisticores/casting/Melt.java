package de.wirezat.realisticores.casting;

import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;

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

    /**
     * Gives what a stack is when molten, found by its common tags.
     *
     * @param stack the stack, may be empty
     * @return metal and amount of the whole stack, empty if it stays solid
     */
    public static Optional<Melt> of(ItemStack stack) {
        for (MoltenMetal metal : ModCasting.METALS) {
            for (Map.Entry<String, Integer> form : AMOUNTS.entrySet()) {
                if (stack.is(TagKey.create(Registries.ITEM,
                        ResourceLocation.fromNamespaceAndPath("c", form.getKey() + metal.tag())))) {
                    return Optional.of(new Melt(metal, form.getValue() * stack.getCount()));
                }
            }
        }
        return Optional.empty();
    }
}
