package de.wirezat.realisticores.casting;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/**
 * What a mold makes of a metal, as recipe viewers show it.
 *
 * @param metal the metal
 * @param mold the mold
 */
public record MoldRecipe(MoltenMetal metal, Mold mold) {
    private static final float TICKS_PER_SECOND = 20;

    /**
     * Lists every cast.
     *
     * @return one recipe per metal and mold that can cast it
     */
    public static List<MoldRecipe> all() {
        return MoltenMetals.all().stream()
                .flatMap(metal -> Arrays.stream(Mold.values()).filter(mold -> mold.casts(metal))
                        .map(mold -> new MoldRecipe(metal, mold))).toList();
    }

    /**
     * Gives what a full cast turns into.
     *
     * @return the finished item
     */
    public ItemStack result() {
        return mold.result(metal, mold.amount());
    }

    /**
     * Gives how long a full cast takes.
     *
     * @param water whether water cools the mold
     * @return time in ticks
     */
    public int time(boolean water) {
        return Cast.time(mold.amount(), water);
    }

    /**
     * Describes how long a full cast takes.
     *
     * @param locale language the numbers are written in
     * @return seconds without and with water
     */
    public Component timeText(Locale locale) {
        DecimalFormat format = new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(locale));
        return Component.translatable("gui.realisticores.casting.time", format.format(time(false) / TICKS_PER_SECOND),
                format.format(time(true) / TICKS_PER_SECOND));
    }
}
