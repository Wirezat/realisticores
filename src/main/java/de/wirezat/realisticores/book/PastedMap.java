package de.wirezat.realisticores.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.level.saveddata.maps.MapId;

/**
 * A map glued onto a page.
 *
 * @param id id of the map
 * @param x world X of the map centre
 * @param z world Z of the map centre
 * @param scale map scale, the power of two of the blocks per pixel
 * @param mark the mark of a survey map, empty for a plain map
 */
public record PastedMap(MapId id, int x, int z, int scale, Optional<Mark> mark) {
    public static final Codec<PastedMap> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MapId.CODEC.fieldOf("id").forGetter(PastedMap::id),
            Codec.INT.fieldOf("x").forGetter(PastedMap::x),
            Codec.INT.fieldOf("z").forGetter(PastedMap::z),
            Codec.INT.fieldOf("scale").forGetter(PastedMap::scale),
            Mark.CODEC.optionalFieldOf("mark").forGetter(PastedMap::mark)).apply(instance, PastedMap::new));
    public static final StreamCodec<ByteBuf, PastedMap> STREAM_CODEC = StreamCodec.composite(
            MapId.STREAM_CODEC, PastedMap::id, ByteBufCodecs.VAR_INT, PastedMap::x, ByteBufCodecs.VAR_INT, PastedMap::z,
            ByteBufCodecs.VAR_INT, PastedMap::scale, ByteBufCodecs.optional(Mark.STREAM_CODEC), PastedMap::mark,
            PastedMap::new);

    /**
     * What a survey map marks.
     *
     * @param ring true for a ring around the point, false for a cross on it
     * @param x world X of the point
     * @param z world Z of the point
     */
    public record Mark(boolean ring, int x, int z) {
        public static final Codec<Mark> CODEC = RecordCodecBuilder.create(instance -> instance.group(
                Codec.BOOL.fieldOf("ring").forGetter(Mark::ring),
                Codec.INT.fieldOf("x").forGetter(Mark::x),
                Codec.INT.fieldOf("z").forGetter(Mark::z)).apply(instance, Mark::new));
        public static final StreamCodec<ByteBuf, Mark> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.BOOL,
                Mark::ring, ByteBufCodecs.VAR_INT, Mark::x, ByteBufCodecs.VAR_INT, Mark::z, Mark::new);
    }
}
