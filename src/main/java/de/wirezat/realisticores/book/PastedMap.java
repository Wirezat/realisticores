package de.wirezat.realisticores.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Optional;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;

/**
 * A map glued onto a page.
 *
 * @param id id of the map
 * @param x world X of the map centre
 * @param z world Z of the map centre
 * @param scale map scale, the power of two of the blocks per pixel
 * @param mark the mark of a survey map, empty for a plain map
 * @param components what the map item carried, such as its name; not sent to the client
 */
public record PastedMap(MapId id, int x, int z, int scale, Optional<Mark> mark, DataComponentPatch components) {
    public static final Codec<PastedMap> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MapId.CODEC.fieldOf("id").forGetter(PastedMap::id),
            Codec.INT.fieldOf("x").forGetter(PastedMap::x),
            Codec.INT.fieldOf("z").forGetter(PastedMap::z),
            Codec.INT.fieldOf("scale").forGetter(PastedMap::scale),
            Mark.CODEC.optionalFieldOf("mark").forGetter(PastedMap::mark),
            DataComponentPatch.CODEC.lenientOptionalFieldOf("components", DataComponentPatch.EMPTY)
                    .forGetter(PastedMap::components)).apply(instance, PastedMap::new));
    public static final StreamCodec<ByteBuf, PastedMap> STREAM_CODEC = StreamCodec.composite(
            MapId.STREAM_CODEC, PastedMap::id, ByteBufCodecs.VAR_INT, PastedMap::x, ByteBufCodecs.VAR_INT, PastedMap::z,
            ByteBufCodecs.VAR_INT, PastedMap::scale, ByteBufCodecs.optional(Mark.STREAM_CODEC), PastedMap::mark,
            (id, x, z, scale, mark) -> new PastedMap(id, x, z, scale, mark, DataComponentPatch.EMPTY));

    /**
     * Describes a map item.
     *
     * @param map the filled map
     * @param data data of the map
     * @param mark the mark of a survey map, empty for a plain map
     * @return the map as it is glued onto a page
     */
    public static PastedMap of(ItemStack map, MapItemSavedData data, Optional<Mark> mark) {
        return new PastedMap(map.get(DataComponents.MAP_ID), data.centerX, data.centerZ, data.scale, mark,
                map.getComponentsPatch());
    }

    /**
     * Turns the map back into an item.
     *
     * @return one filled map as it was before
     */
    public ItemStack toStack() {
        ItemStack map = new ItemStack(Items.FILLED_MAP);
        map.applyComponents(components);
        map.set(DataComponents.MAP_ID, id);
        return map;
    }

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
