package de.wirezat.realisticores.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.wirezat.realisticores.indicator.Grains;
import de.wirezat.realisticores.indicator.IndicatorLook;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * One wash that held grains.
 *
 * @param pos the washed block
 * @param grains grains of the wash
 * @param look sprite of the mineral with a look in the wash, empty if none has one
 */
public record Wash(BlockPos pos, Grains grains, Optional<IndicatorLook> look) {
    public static final Codec<Wash> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BlockPos.CODEC.fieldOf("pos").forGetter(Wash::pos),
            Grains.CODEC.fieldOf("grains").forGetter(Wash::grains),
            IndicatorLook.CODEC.optionalFieldOf("look").forGetter(Wash::look)).apply(instance, Wash::new));
    public static final StreamCodec<ByteBuf, Wash> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, Wash::pos, Grains.STREAM_CODEC, Wash::grains,
            ByteBufCodecs.optional(IndicatorLook.STREAM_CODEC), Wash::look, Wash::new);
}
