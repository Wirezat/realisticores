package de.wirezat.realisticores.greisen;

/** How much tin a dome carries: a third barren, a third poor, a third rich, averaging the shares in the data. */
public final class DomeGrade {
    public static final double BARREN = 0.15;
    public static final double POOR = 0.7;
    public static final double RICH = 2.15;

    private DomeGrade() {
    }

    /**
     * Picks the grade factor of a dome.
     *
     * @param roll uniform value in [0, 1)
     * @return factor on the graded ore shares
     */
    public static double roll(double roll) {
        return roll < 1.0 / 3.0 ? BARREN : roll < 2.0 / 3.0 ? POOR : RICH;
    }
}
