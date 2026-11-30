package de.wirezat.realisticores.ore;

import java.util.List;

/**
 * How an indicator mineral looks in the pan: one of n sprites, picked by the grade of its deposit or by the way its
 * grains travelled along the trail.
 *
 * <p>By grade: exactly four sprites, in the order pale (under 5 g of the mineral in the wash), barren (grade 0), poor
 * (grade under 1) and rich. By way: at least one sprite; the trail length of the mineral is split into equal parts,
 * one per sprite, and the last sprite holds to the end of the trail.
 *
 * @param byWay true to pick by the way along the trail, false to pick by grade
 * @param sprites sprite names under {@code textures/gui/sprites/pan/}
 */
public record Look(boolean byWay, List<String> sprites) {
    private static final int GRADE_SPRITES = 4;

    /**
     * Checks the number of sprites.
     *
     * @throws IllegalArgumentException if there are no sprites, or not four when picked by grade
     */
    public Look {
        if (sprites.isEmpty() || !byWay && sprites.size() != GRADE_SPRITES) {
            throw new IllegalArgumentException("A pan look needs " + (byWay ? "at least one sprite"
                    : GRADE_SPRITES + " sprites (pale, barren, poor, rich)") + ", got " + sprites);
        }
        sprites = List.copyOf(sprites);
    }
}
