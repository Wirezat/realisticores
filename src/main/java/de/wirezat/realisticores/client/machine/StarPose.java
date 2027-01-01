package de.wirezat.realisticores.client.machine;

import java.util.ArrayList;
import java.util.List;

/** How the captive nether star looks at one moment: its place, its limbs, its colours and what flies around it. */
final class StarPose {
    float x;
    float y;
    float rot;
    final float[][] bend = new float[4][2];
    final float[] reach = {1, 1, 1, 1};
    Eyes eyes = Eyes.OPEN;
    final float[] look = new float[2];
    float soot;
    float dim;
    float red;
    float hot;
    float shake;
    float jx;
    float jy;
    float bars;
    float push;
    float size = 1;
    float lit;
    float[] win;
    final float[] drift = new float[2];
    final float[] slot = new float[2];
    boolean touch;
    float volt;
    float xray;
    final List<Bit> bits = new ArrayList<>();
    boolean hidden;
    Spray spray;
    float deep;
    boolean surface;
    final float[] at = {7, 3.7F, 1.3F};
    float lie;
    float yaw;
    float[] flee;
    float[] roam;

    /** Which halves of the eyes show. */
    enum Eyes {
        OPEN, LOW, HIGH, SHUT
    }

    /**
     * A coloured pixel near the star.
     *
     * @param x distance from the middle of the star to the right in pixels of its texture
     * @param y distance downwards
     * @param color colour as 0xRRGGBB
     * @param height distance in front of the star, or above it while it lies, in block pixels
     */
    record Bit(float x, float y, int color, float height) {
        private static final float HEIGHT = 0.4F;

        /**
         * Creates a pixel close to the star.
         *
         * @param x distance from the middle of the star to the right in pixels of its texture
         * @param y distance downwards
         * @param color colour as 0xRRGGBB
         */
        Bit(double x, double y, int color) {
            this((float) x, (float) y, color, HEIGHT);
        }
    }

    /**
     * Drops that a fall into the river throws up.
     *
     * @param x place of the splash in the block from the left in pixels
     * @param z depth of the splash in the block in pixels
     * @param window distance of the splash from the slot in the window in pixels
     * @param drops the drops, with X and Z in block pixels from the middle of the splash and their height
     */
    record Spray(float x, float z, float window, List<Bit> drops) {
    }

    /**
     * Turns the joints.
     *
     * @param degrees angle of the inner and the outer joint for each of the four spikes: top, right, bottom, left
     * @return this pose
     */
    StarPose bend(double[][] degrees) {
        for (int spike = 0; spike < bend.length; spike++) {
            bend[spike][0] = (float) degrees[spike][0];
            bend[spike][1] = (float) degrees[spike][1];
        }
        return this;
    }

    /**
     * Stretches the spikes.
     *
     * @param top length of the upper spike compared to the texture
     * @param right length of the right spike
     * @param bottom length of the lower spike
     * @param left length of the left spike
     * @return this pose
     */
    StarPose reach(double top, double right, double bottom, double left) {
        reach[0] = (float) top;
        reach[1] = (float) right;
        reach[2] = (float) bottom;
        reach[3] = (float) left;
        return this;
    }

    /**
     * Sets the eyes.
     *
     * @param eyes which halves show
     * @param right pixels they look to the right
     * @param down pixels they look downwards
     * @return this pose
     */
    StarPose eyes(Eyes eyes, double right, double down) {
        this.eyes = eyes;
        look[0] = (float) right;
        look[1] = (float) down;
        return this;
    }

    /**
     * Moves the star away from its place at the grate.
     *
     * @param right distance to the right in block pixels
     * @param up distance upwards
     * @return this pose
     */
    StarPose drift(double right, double up) {
        drift[0] = (float) right;
        drift[1] = (float) up;
        return this;
    }

    /**
     * Sets the place in the block.
     *
     * @param x place from the left in pixels
     * @param y height
     * @param z depth
     * @return this pose
     */
    StarPose at(double x, double y, double z) {
        at[0] = (float) x;
        at[1] = (float) y;
        at[2] = (float) z;
        return this;
    }

    /**
     * Sets a place in the window outside the slot.
     *
     * @param x distance from the slot to the right in pixels
     * @param y distance downwards
     * @param size size compared to the slot
     * @param floor row in the window where the star is cut off, 0 for none
     * @return this pose
     */
    StarPose win(double x, double y, double size, double floor) {
        win = new float[] {(float) x, (float) y, (float) size, (float) floor};
        return this;
    }

    /**
     * Adds pixels around the star.
     *
     * @param more the pixels
     * @return this pose
     */
    StarPose bits(List<Bit> more) {
        bits.addAll(more);
        return this;
    }
}
