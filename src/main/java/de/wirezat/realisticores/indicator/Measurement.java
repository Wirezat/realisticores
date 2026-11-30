package de.wirezat.realisticores.indicator;

import org.jetbrains.annotations.Nullable;

/**
 * Indicator grains measured at one position.
 *
 * @param grains the measured grains
 * @param source trail the grains belong to, or null without grains
 * @param look sprite of the mineral with a look in the wash, or null if none has one
 */
public record Measurement(Grains grains, @Nullable Trail source, @Nullable IndicatorLook look) {
    public static final Measurement NONE = new Measurement(Grains.NONE, null, null);

    /**
     * Measures the grains of one trail at a position and picks their look.
     *
     * @param source the strongest trail at the position
     * @param params trail settings of the deposit
     * @param grade grade of the deposit of the trail, 0 for barren and 1 for rich deposits
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return the measurement, without a source if no grains are found
     */
    public static Measurement of(PlumePath<?> source, PlumeParams params, double grade, long seed, int x, int z) {
        Grains grains = Grains.measure(Plume.densities(source, x, z, params), seed, x, z);
        return new Measurement(grains, grains.isEmpty() ? null : source,
                IndicatorLook.of(source, x, z, params, grains, grade));
    }
}
