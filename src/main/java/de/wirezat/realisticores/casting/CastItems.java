package de.wirezat.realisticores.casting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/**
 * Items a molten metal turns into.
 *
 * @param nugget item made of 10 mB, empty if the metal has none; air counts as none
 * @param ingot item made of 90 mB
 * @param block item made of 810 mB, empty if the metal has none; air counts as none
 */
public record CastItems(Optional<Item> nugget, Item ingot, Optional<Item> block) {
    public static final Codec<CastItems> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("nugget").forGetter(CastItems::nugget),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("ingot").forGetter(CastItems::ingot),
            BuiltInRegistries.ITEM.byNameCodec().optionalFieldOf("block").forGetter(CastItems::block))
            .apply(instance, CastItems::new));

    public CastItems {
        nugget = nugget.filter(item -> item != Items.AIR);
        block = block.filter(item -> item != Items.AIR);
    }

    /**
     * Names the items of a metal that has all three.
     *
     * @param nugget item made of 10 mB
     * @param ingot item made of 90 mB
     * @param block item made of 810 mB
     */
    public CastItems(Item nugget, Item ingot, Item block) {
        this(Optional.of(nugget), ingot, Optional.of(block));
    }
}
