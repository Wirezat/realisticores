package de.wirezat.realisticores.client.machine;

/** The captive nether stars near the player. */
final class Stars {
    private Stars() {
    }

    /** Notices when the player comes back to a forge after a long time. */
    static final class Visit {
        private static final int ABSENCE = 6000;
        private static final double CLOSE = 5;

        private long last = -ABSENCE;
        private boolean open;

        /**
         * Takes note that the player is near.
         *
         * @param gameTime current game time in ticks
         * @param distance distance to the forge in blocks
         * @param star whether there is a star in the forge
         * @param running whether the forge runs
         * @return true in the one tick in which the star sees the player again
         */
        boolean welcome(long gameTime, double distance, boolean star, boolean running) {
            open |= gameTime - last >= ABSENCE;
            last = gameTime;
            if (!open || distance > CLOSE) {
                return false;
            }
            open = false;
            return star && !running;
        }
    }
}
