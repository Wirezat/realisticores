package de.wirezat.realisticores.client.book;

/**
 * One side of an open book.
 *
 * @param anchor number of the occurrence or guide chapter that starts here, 0 for none
 * @param drawer draws the side
 */
record Side(int anchor, Drawer drawer) {
    static final Side BLANK = new Side(0, (canvas, x, y) -> {
    });

    /** Draws a side or a part of it. */
    @FunctionalInterface
    interface Drawer {
        /**
         * Draws at a position.
         *
         * @param canvas canvas to draw on
         * @param x left edge in pixels
         * @param y top edge in pixels
         */
        void draw(BookCanvas canvas, int x, int y);
    }
}
