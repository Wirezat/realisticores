package de.wirezat.realisticores.casting;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;

/**
 * Items a molten metal turns into.
 *
 * @param nugget item made of 10 mB
 * @param ingot item made of 90 mB
 * @param block item made of 810 mB
 */
public record CastItems(Item nugget, Item ingot, Item block) {
    public static final Codec<CastItems> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("nugget").forGetter(CastItems::nugget),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("ingot").forGetter(CastItems::ingot),
            BuiltInRegistries.ITEM.byNameCodec().fieldOf("block").forGetter(CastItems::block))
            .apply(instance, CastItems::new));
}
