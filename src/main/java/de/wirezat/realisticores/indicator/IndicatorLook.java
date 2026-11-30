package de.wirezat.realisticores.indicator;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.wirezat.realisticores.ore.Look;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import org.jetbrains.annotations.Nullable;

/**
 * The sprite one indicator mineral of a wash shows in the pan.
 *
 * @param indicator indicator id
 * @param sprite sprite name under {@code textures/gui/sprites/pan/}
 */
public record IndicatorLook(String indicator, String sprite) {
    public static final Codec<IndicatorLook> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("indicator").forGetter(IndicatorLook::indicator),
            Codec.STRING.fieldOf("sprite").forGetter(IndicatorLook::sprite)).apply(instance, IndicatorLook::new));
    public static final StreamCodec<ByteBuf, IndicatorLook> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, IndicatorLook::indicator, ByteBufCodecs.STRING_UTF8, IndicatorLook::sprite,
            IndicatorLook::new);

    /**
     * Picks the look of a wash: the first indicator of the trail settings that has a look and grains in the wash.
     *
     * @param path trail the grains belong to
     * @param x world X of the wash
     * @param z world Z of the wash
     * @param params trail settings of the deposit
     * @param grains grains of the wash
     * @param grade grade of the deposit of the trail, 0 for barren and 1 for rich deposits
     * @return the look, null if no mineral with a look is in the wash
     */
    public static @Nullable IndicatorLook of(PlumePath<?> path, int x, int z, PlumeParams params, Grains grains,
            double grade) {
        for (PlumeParams.IndicatorParams indicator : params.indicators()) {
            int tenths = grains.get(indicator.id());
            if (indicator.look().isPresent() && tenths > 0) {
                Look look = indicator.look().get();
                return new IndicatorLook(indicator.id(), look.byWay()
                        ? look.atWay(Plume.travelled(path, x, z), indicator.length())
                        : look.atGrade(grade, tenths));
            }
        }
        return null;
    }
}
