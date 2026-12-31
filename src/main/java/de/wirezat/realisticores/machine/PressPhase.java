package de.wirezat.realisticores.machine;

/** Maps the progress of the crystal press to its motion: only the holding takes longer in a longer run. */
public final class PressPhase {
    private static final int CLOSING_TICKS = 26;
    private static final int OPENING_TICKS = 34;
    private static final float CLOSED = 0.13F;
    private static final float OPENING = 0.83F;
    private static final int SHORTEST_STRETCHED = 200;

    private PressPhase() {
    }

    /**
     * Gives the point in the motion of the press.
     *
     * @param progress ticks the run has taken so far
     * @param total ticks the run needs
     * @return point from 0 to 1
     */
    public static float of(float progress, int total) {
        if (total < SHORTEST_STRETCHED) {
            return progress / total;
        }
        if (progress < CLOSING_TICKS) {
            return CLOSED * progress / CLOSING_TICKS;
        }
        int opening = total - OPENING_TICKS;
        if (progress > opening) {
            return OPENING + (1 - OPENING) * (progress - opening) / OPENING_TICKS;
        }
        return CLOSED + (OPENING - CLOSED) * (progress - CLOSING_TICKS) / (opening - CLOSING_TICKS);
    }
}
