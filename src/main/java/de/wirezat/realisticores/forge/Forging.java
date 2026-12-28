package de.wirezat.realisticores.forge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.wirezat.realisticores.RealisticOres;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import org.jetbrains.annotations.Nullable;

/**
 * What an item is forged into on an anvil, without experience and one to one.
 *
 * @param result item each input item becomes
 */
public record Forging(Item result) {
    public static final Codec<Forging> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("result").forGetter(Forging::result))
            .apply(instance, Forging::new));
    public static final DataMapType<Item, Forging> DATA = DataMapType.builder(
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "forging"), Registries.ITEM, CODEC)
            .synced(CODEC, true).build();

    /**
     * Lists what can be forged, for the recipe viewers.
     *
     * @return forged item by input item
     */
    public static Map<Item, Item> all() {
        return BuiltInRegistries.ITEM.getDataMap(DATA).entrySet().stream().collect(Collectors.toMap(
                entry -> BuiltInRegistries.ITEM.get(entry.getKey()), entry -> entry.getValue().result()));
    }

    /**
     * Forges the stacks in the two input slots of an anvil.
     *
     * @param left stack in the left slot, forged as a whole
     * @param right stack in the right slot; forging needs it empty
     * @return the forged stack, or an empty stack if there is nothing to forge
     */
    public static ItemStack resultFor(ItemStack left, ItemStack right) {
        return resultFor(left.getItemHolder().getData(DATA), left, right);
    }

    /**
     * Forges the left stack as a whole.
     *
     * @param forging what the left item is forged into, or null if it cannot be forged
     * @param left stack in the left slot
     * @param right stack in the right slot; forging needs it empty
     * @return as many result items as the left stack holds, or an empty stack
     */
    static ItemStack resultFor(@Nullable Forging forging, ItemStack left, ItemStack right) {
        return forging == null || !right.isEmpty() ? ItemStack.EMPTY : new ItemStack(forging.result, left.getCount());
    }

    /**
     * Gives the chance that an anvil takes damage while a stack is forged.
     *
     * @param perItem chance per forged item, from 0 to 1
     * @param count number of forged items
     * @return chance from 0 to 1 that at least one item damages the anvil
     */
    static float breakChance(float perItem, int count) {
        return 1.0F - (float) Math.pow(1.0F - perItem, count);
    }
}
