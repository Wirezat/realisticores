package de.wirezat.realisticores.machine;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import de.wirezat.realisticores.casting.Melt;
import de.wirezat.realisticores.smelter.ModSmelter;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Colours an item has while a machine works on it, as 0xRRGGBB.
 *
 * @param melt colour of the liquid
 * @param glow colour of the light, the flames and the sparks above it
 */
public record MeltColor(int melt, int glow) {
    public static final MeltColor DEFAULT = new MeltColor(0xF79A2A, 0xFF9A2C);
    private static final Codec<Integer> COLOR = TextColor.CODEC.xmap(TextColor::getValue, TextColor::fromRgb);
    public static final Codec<MeltColor> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            COLOR.fieldOf("melt").forGetter(MeltColor::melt),
            COLOR.fieldOf("glow").forGetter(MeltColor::glow))
            .apply(instance, MeltColor::new));

    /**
     * Gives the colours of an item.
     *
     * @param item the item
     * @return its colours, those of its metal if it has none of its own, glowing orange without either
     */
    public static MeltColor of(Item item) {
        return own(item).or(() -> Melt.of(new ItemStack(item))
                .flatMap(melt -> own(melt.metal().ownItems().get().ingot()))).orElse(DEFAULT);
    }

    /**
     * Looks up the colours of an item.
     *
     * @param item the item
     * @return its entry in the data map {@code melt_color}
     */
    private static Optional<MeltColor> own(Item item) {
        return Optional.ofNullable(BuiltInRegistries.ITEM.wrapAsHolder(item).getData(ModSmelter.MELT_COLORS));
    }

    /**
     * Gives the colour of the hottest spots of the liquid.
     *
     * @return the colour as 0xRRGGBB
     */
    public int hot() {
        return hot(16) << 16 | hot(8) << 8 | hot(0);
    }

    /**
     * Colours a pixel of a neutral animation.
     *
     * @param run pixel of the machine itself as 0xRRGGBB
     * @param layer how much liquid (red), hot spot (green) and light (blue) lies on it
     * @return the coloured pixel as 0xRRGGBB
     */
    public int mix(int run, int layer) {
        return mix(run, layer, 16) << 16 | mix(run, layer, 8) << 8 | mix(run, layer, 0);
    }

    /**
     * Gives one channel of the hottest colour.
     *
     * @param shift position of the channel in bits: 16 red, 8 green, 0 blue
     * @return the channel, 0 to 255
     */
    private int hot(int shift) {
        return Math.min(255, (melt >> shift & 255) * 3 / 2 + 60);
    }

    /**
     * Colours one channel of a pixel.
     *
     * @param run pixel of the machine itself as 0xRRGGBB
     * @param layer how much liquid, hot spot and light lies on it
     * @param shift position of the channel in bits: 16 red, 8 green, 0 blue
     * @return the channel, 0 to 255
     */
    private int mix(int run, int layer, int shift) {
        int light = (layer >> 16 & 255) * (melt >> shift & 255) + (layer >> 8 & 255) * hot(shift)
                + (layer & 255) * (glow >> shift & 255);
        return Math.min(255, (run >> shift & 255) + light / 255);
    }
}
