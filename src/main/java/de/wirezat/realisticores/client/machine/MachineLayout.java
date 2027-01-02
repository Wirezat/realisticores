package de.wirezat.realisticores.client.machine;

/**
 * Places in the window of a machine, in pixels from its upper left corner.
 *
 * @param pictureX left edge of the moving picture
 * @param pictureY top edge of the moving picture and of the progress bar
 * @param pictureWidth columns of the picture sheet that are shown
 * @param barWidth width of the progress bar, which ends where the picture starts
 * @param flameX left edge of the flame
 * @param flameY top edge of the flame
 * @param bottom row below everything the machine shows
 */
public record MachineLayout(int pictureX, int pictureY, int pictureWidth, int barWidth, int flameX, int flameY,
        int bottom) {
    public static final int PICTURE_SIZE = 60;
    static final MachineLayout PRESS = new MachineLayout(66, 17, MachineSheets.WIDTH, 7, 37, 40, 80);
    static final MachineLayout SMELTER = new MachineLayout(62, 19, 65, 8, 31, 65, 84);

    /**
     * Gives the places in the window of a machine.
     *
     * @param machine block id of the machine
     * @return the places
     */
    public static MachineLayout of(String machine) {
        return machine.equals(MachinePicture.PRESS) ? PRESS : SMELTER;
    }

    /**
     * Gives the left edge of the progress bar.
     *
     * @return the column
     */
    int barX() {
        return pictureX - barWidth;
    }
}
