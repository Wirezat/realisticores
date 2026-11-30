package de.wirezat.realisticores.greisen;

/** How deep erosion has cut into a dome: depth of its roof, the top of the greisen cap, below the terrain. */
public enum Stage {
    SLIGHT(45),
    MODERATE(20),
    DEEP(-5);

    private final int cover;

    Stage(int cover) {
        this.cover = cover;
    }

    /**
     * Gives how far the roof lies below the terrain.
     *
     * @return blocks from the terrain down to the roof; negative when the cap is cut at the surface
     */
    public int cover() {
        return cover;
    }

    /**
     * Picks a stage: slight 25 %, moderate 50 %, deep 25 %.
     *
     * @param roll uniform value in [0, 1)
     * @return the stage
     */
    public static Stage of(double roll) {
        return roll < 0.25 ? SLIGHT : roll < 0.75 ? MODERATE : DEEP;
    }
}
