package de.wirezat.realisticores.smelter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;

/**
 * What a nether star in the furnace means for a smelter recipe. No recipe consumes the star.
 *
 * @param needed whether the recipe only runs with a star
 * @param count number of results one run yields with a star, empty if the star does not change it
 */
public record StarRule(boolean needed, Optional<Integer> count) {
    public static final StarRule NONE = new StarRule(false, Optional.empty());

    public static final MapCodec<StarRule> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            Codec.BOOL.optionalFieldOf("nether_star", false).forGetter(StarRule::needed),
            Codec.intRange(1, Item.ABSOLUTE_MAX_STACK_SIZE).optionalFieldOf("nether_star_count")
                    .forGetter(StarRule::count))
            .apply(instance, StarRule::new));

    public static final StreamCodec<ByteBuf, StarRule> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.BOOL, StarRule::needed,
            ByteBufCodecs.optional(ByteBufCodecs.VAR_INT), StarRule::count,
            StarRule::new);
}
