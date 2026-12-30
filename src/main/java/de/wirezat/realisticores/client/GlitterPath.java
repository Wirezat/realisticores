package de.wirezat.realisticores.client;

/**
 * Way of a spark: it glints on the bed, rises to the water surface and fades there.
 *
 * @param start Y where the spark appears
 * @param surface Y where it fades, at least the start
 */
record GlitterPath(double start, double surface) {
    static final int GLINT_TICKS = 10;
    static final int LAST_FRAME = 11;
    private static final int FADE_TICKS = 6;
    private static final double RISE_SPEED = 0.045;
    private static final int FIRST_RISE_FRAME = 5;
    private static final int RISE_FRAMES = 4;
    private static final int FIRST_FADE_FRAME = 9;

    /**
     * Gives how long the spark lives.
     *
     * @return ticks from the glint to the end of the fading
     */
    int lifetime() {
        return GLINT_TICKS + climb() + FADE_TICKS;
    }

    /**
     * Gives the height of the spark.
     *
     * @param age ticks since it appeared
     * @return Y, never above the surface
     */
    double height(int age) {
        return Math.min(surface, start + Math.max(0, age - GLINT_TICKS) * RISE_SPEED);
    }

    /**
     * Gives the picture of the spark.
     *
     * @param age ticks since it appeared, below the lifetime
     * @return 0 to 4 while it glints, 5 to 8 while it rises, 9 to 11 while it fades
     */
    int frame(int age) {
        if (age < GLINT_TICKS) {
            return age / 2;
        }
        int risen = age - GLINT_TICKS;
        return risen < climb() ? FIRST_RISE_FRAME + risen / 3 % RISE_FRAMES
                : Math.min(LAST_FRAME, FIRST_FADE_FRAME + (risen - climb()) / 2);
    }

    /**
     * Gives how long the spark rises.
     *
     * @return ticks from the bed to the surface
     */
    private int climb() {
        return (int) Math.ceil((surface - start) / RISE_SPEED);
    }
}
