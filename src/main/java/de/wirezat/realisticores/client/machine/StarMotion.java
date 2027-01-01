package de.wirezat.realisticores.client.machine;

import de.wirezat.realisticores.client.machine.StarPose.Bit;
import de.wirezat.realisticores.client.machine.StarScene.Cue;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import net.minecraft.util.Mth;

/** Formulas the scenes of the captive nether star share. */
final class StarMotion {
    private StarMotion() {
    }

    /**
     * Follows a curve through given points, smooth between them.
     *
     * @param t time
     * @param points pairs of time and value in the order of time
     * @return value at that time, before the first and after the last point the value there
     */
    static double keys(double t, double... points) {
        if (t <= points[0]) {
            return points[1];
        }
        for (int i = 2; i < points.length; i += 2) {
            if (t <= points[i]) {
                return Mth.lerp(ease((t - points[i - 2]) / (points[i] - points[i - 2])), points[i - 1],
                        points[i + 1]);
            }
        }
        return points[points.length - 1];
    }

    /**
     * Smooths a way at both ends.
     *
     * @param share share of the way, 0 to 1
     * @return smoothed share
     */
    static double ease(double share) {
        return share * share * (3 - 2 * share);
    }

    /**
     * Swings around zero.
     *
     * @param t time in seconds
     * @param hertz swings per second
     * @param size largest value
     * @return value at that time
     */
    static double swing(double t, double hertz, double size) {
        return size * Math.sin(t * hertz * 2 * Math.PI);
    }

    /**
     * Gives a number that looks random but is always the same for the same place.
     *
     * @param x first coordinate
     * @param y second coordinate
     * @return number from 0 to 1
     */
    static double noise(double x, double y) {
        double value = Math.sin(x * 12.9 + y * 78.2) * 43758.5;
        return value - Math.floor(value);
    }

    /**
     * Lets the spikes hang.
     *
     * @param strength 0 for not at all to 1
     * @return angles of the joints of the four spikes
     */
    static double[][] droop(double strength) {
        return new double[][] {{60 * strength, 85 * strength}, {55 * strength, 35 * strength}, {0, 0},
            {-55 * strength, -35 * strength}};
    }

    /**
     * Rolls the spikes up.
     *
     * @param strength 0 for not at all to 1
     * @return angles of the joints of the four spikes
     */
    static double[][] ball(double strength) {
        double[] spike = {60 * strength, 80 * strength};
        return new double[][] {spike, spike, spike, spike};
    }

    /**
     * Picks a number.
     *
     * @param random source of chance from 0 to 1
     * @param from smallest number
     * @param to largest number
     * @return the number
     */
    static double rand(DoubleSupplier random, double from, double to) {
        return from + random.getAsDouble() * (to - from);
    }

    /**
     * Picks how long a scene lasts: the chance to stop grows with time.
     *
     * @param random source of chance from 0 to 1
     * @param least shortest time
     * @param most longest time
     * @return the time, in half of the cases in the first 40 percent of the span
     */
    static double lasting(DoubleSupplier random, double least, double most) {
        double halves = -Math.log(1 - random.getAsDouble()) / Math.log(2);
        return least + (most - least) * Math.min(1, 0.4 * Math.sqrt(halves));
    }

    /**
     * Lets soot fly off.
     *
     * @param t time in seconds
     * @param from when it starts
     * @param time how long it flies
     * @return the flying pixels
     */
    static List<Bit> fling(double t, double from, double time) {
        List<Bit> bits = new ArrayList<>();
        double k = (t - from) / time;
        for (int i = 0; k > 0 && k < 1 && i < 10; i++) {
            bits.add(new Bit(Math.cos(i * 2.4) * (3 + i % 4 * 2.5) * k * 1.6,
                    Math.sin(i * 2.4) * (3 + i % 3 * 3) * k * 1.4 + 5 * k * k, 0x5B5055));
        }
        return bits;
    }

    /**
     * Repeats a sound.
     *
     * @param from first time in seconds
     * @param to end, no sound starts at or after it
     * @param gap gives the time to the next sound
     * @param role what the sound expresses
     * @param share share of its loudest volume
     * @return the sounds
     */
    static List<Cue> every(double from, double to, DoubleSupplier gap, StarVoice.Role role, double share) {
        List<Cue> cues = new ArrayList<>();
        for (double t = from; t < to; t += gap.getAsDouble()) {
            cues.add(new Cue(t, role, share));
        }
        return cues;
    }
}
