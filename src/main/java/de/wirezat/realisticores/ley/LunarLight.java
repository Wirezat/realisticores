package de.wirezat.realisticores.ley;

/** Light levels of lunar ore by time of day and moon phase. */
public final class LunarLight {
    private static final int NIGHT_LEVEL = 7;
    private static final int FULL_MOON_LEVEL = 12;

    private LunarLight() {
    }

    /**
     * Gives the light level lunar ore shines with.
     *
     * @param night true if it is night in the level
     * @param moonPhase moon phase, 0 for full moon
     * @return 0 by day, 7 at night, 12 at night with a full moon
     */
    public static int level(boolean night, int moonPhase) {
        if (!night) {
            return 0;
        }
        return moonPhase == 0 ? FULL_MOON_LEVEL : NIGHT_LEVEL;
    }
}
