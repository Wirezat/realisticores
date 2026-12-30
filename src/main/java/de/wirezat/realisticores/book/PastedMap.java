package de.wirezat.realisticores.book;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.world.level.saveddata.maps.MapId;

/**
 * A map glued onto a page.
 *
 * @param id id of the map
 * @param mark the mark of a survey map, empty for a plain map
 */
public record PastedMap(MapId id, Optional<Mark> mark) {
    public static final Codec<PastedMap> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            MapId.CODEC.fieldOf("id").forGetter(PastedMap::id),
            Mark.CODEC.optionalFieldOf("mark").forGetter(PastedMap::mark)).apply(instance, PastedMap::new));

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
    }
}
