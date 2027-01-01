package de.wirezat.realisticores.client.machine;

import static de.wirezat.realisticores.client.machine.StarMotion.droop;
import static de.wirezat.realisticores.client.machine.StarMotion.ease;
import static de.wirezat.realisticores.client.machine.StarMotion.every;
import static de.wirezat.realisticores.client.machine.StarMotion.fling;
import static de.wirezat.realisticores.client.machine.StarMotion.keys;
import static de.wirezat.realisticores.client.machine.StarMotion.lasting;
import static de.wirezat.realisticores.client.machine.StarMotion.noise;
import static de.wirezat.realisticores.client.machine.StarMotion.rand;
import static de.wirezat.realisticores.client.machine.StarMotion.swing;

import de.wirezat.realisticores.client.machine.StarPose.Bit;
import de.wirezat.realisticores.client.machine.StarPose.Eyes;
import de.wirezat.realisticores.client.machine.StarPose.Spray;
import de.wirezat.realisticores.client.machine.StarScene.Cue;
import de.wirezat.realisticores.client.machine.StarScene.Mood;
import de.wirezat.realisticores.client.machine.StarVoice.Role;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import net.minecraft.util.Mth;

/** What the captive nether star does in the river of fire and in the pan above it. */
final class StarRiverScenes {
    private static final double PLUNGE = 3.6;
    private static final double RETURN = 7;
    private static final double LAUNCH = 4.2;
    private static final double SOOTY = 3.6;
    private static final double LEAP_FROM_PAN = 0.7;
    private static final double LEAP_FROM_RIVER = 0.35;
    private static final double RISE = 0.6;
    private static final double SPLASH = 0.75;
    private static final double SHORE = 3.9;
    private static final double FAR_SHORE = 12.1;
    private static final double FRONT = 3.8;
    private static final double RIVER_HEIGHT = 6.03;
    private static final float PAN_HEIGHT = 9;
    private static final int STEPS = 20;
    private static final int FOAM = 0xD8F3FF;
    private static final int WATER = 0x86C8FA;
    private static final int WHITE = 0xFFFFFF;
    private static final int COUGH = 0x6B5F64;
    private static final int LIGHT_SMOKE = 0xC9C2C4;
    private static final int SMOKE = 0x8D868A;
    private static final int SWEAT = 0x8FD8FF;
    private static final int[] BUBBLES = {-3, 2, 0};
    private static final int[] FUMES = {-3, 1, 3};

    private StarRiverScenes() {
    }

    /**
     * A fall into the river.
     *
     * @param from when it happens in seconds
     * @param x place in the block from the left in pixels
     * @param z depth in the block in pixels
     * @param window distance from the slot in the window in pixels
     * @param size strength
     */
    private record Fall(double from, double x, double z, double window, double size) {
    }

    /**
     * A moment of the free swim.
     *
     * @param x place in the block from the left in pixels
     * @param z depth in the block in pixels
     * @param yaw heading in radians
     * @param pace speed compared to the fastest
     */
    private record Stroke(double x, double z, double yaw, double pace) {
    }

    /**
     * A place in the pan where the star lies for a while.
     *
     * @param at when it moves there in seconds
     * @param x place in the block from the left in pixels
     * @param z depth in the block in pixels
     * @param turn angle in degrees
     * @param right bend of the right spike in degrees
     * @param left bend of the left spike in degrees
     * @param wake whether its eyes are open
     */
    private record Spot(double at, double x, double z, double turn, double right, double left, boolean wake) {
    }

    /**
     * Lets rings spread on the river.
     *
     * @param t time since the scene began in seconds
     * @param starts when each ring starts in seconds
     * @return the pixels of the rings
     */
    private static List<Bit> rings(double t, double... starts) {
        List<Bit> bits = new ArrayList<>();
        for (double start : starts) {
            double k = t - start;
            for (int i = 0; k > 0 && k < 1 && i < 16; i++) {
                double angle = i * Math.PI / 8;
                bits.add(new Bit(Math.round(Math.cos(angle) * (5 + 5 * k)), Math.round(Math.sin(angle) * (5 + 4 * k)),
                        k < 0.5 ? FOAM : WATER));
            }
        }
        return bits;
    }

    /**
     * Lets bubbles rise over the star.
     *
     * @param t time since the scene began in seconds
     * @return the pixels of the bubbles
     */
    private static List<Bit> bubbles(double t) {
        List<Bit> bits = new ArrayList<>();
        for (int i = 0; i < BUBBLES.length; i++) {
            bits.add(new Bit(BUBBLES[i], 3 - 7 * ((t * 0.7 + i * 0.37) % 1), FOAM));
        }
        return bits;
    }

    /**
     * Shows the drops of a fall into the river.
     *
     * @param t time since the scene began in seconds
     * @param falls the falls into the river
     * @return the drops of the fall that happens now, or null
     */
    private static Spray splash(double t, Fall... falls) {
        for (Fall fall : falls) {
            double k = (t - fall.from()) / SPLASH;
            if (k < 0 || k >= 1) {
                continue;
            }
            List<Bit> drops = new ArrayList<>();
            for (int i = 0; i < 20; i++) {
                double angle = i * Math.PI / 10;
                double far = (0.7 + 1.7 * k) * fall.size();
                drops.add(new Bit((float) (Math.cos(angle) * far), (float) (Math.sin(angle) * far),
                        k < 0.5 ? FOAM : WATER, 0.1F));
            }
            for (int i = 0; i < 14; i++) {
                double angle = i * 2.4;
                double far = (0.3 + (1.1 + i % 3 * 0.5) * k) * fall.size();
                double height = (4.5 + i % 4 * 1.6) * fall.size() * k * (1 - k / (SPLASH + i % 3 * 0.12));
                if (height > 0) {
                    drops.add(new Bit((float) (Math.cos(angle) * far), (float) (Math.sin(angle) * far),
                            i % 3 > 0 ? WHITE : FOAM, (float) height));
                }
            }
            return new Spray((float) fall.x(), (float) fall.z(), (float) fall.window(), drops);
        }
        return null;
    }

    /**
     * Lowers the star backwards into the river.
     *
     * @param deep depth, 0 at the grate to 1 under the surface
     * @return a new pose
     */
    private static StarPose sunk(double deep) {
        StarPose pose = new StarPose().at(7, 3.7, 1.3 + 3.3 * deep);
        pose.deep = (float) deep;
        pose.lie = (float) Math.asin(Mth.clamp((0.2 + 3.3 * deep) / 2.4, 0, 0.78));
        pose.surface = true;
        return pose;
    }

    /**
     * Shows how the star falls backwards into the river.
     *
     * @param t time since the scene began in seconds
     * @return a new pose
     */
    private static StarPose plunge(double t) {
        double arms = keys(t, 0.3, 0, 1.1, 1, 2.4, 1, 3, 0);
        double paddle = swing(t, 1.6, 20) * arms;
        StarPose pose = sunk(keys(t, 1.2, 0, PLUNGE, 1))
                .bend(new double[][] {{0, 0}, {-40 * arms, -30 * arms + paddle}, {0, 0},
                    {40 * arms, 30 * arms + paddle}})
                .eyes(t < 2.7 ? Eyes.OPEN : Eyes.SHUT, 0, 0).bits(rings(t, 2, 2.8));
        pose.rot = (float) (swing(t, 0.9, 8) * arms);
        return pose;
    }

    /**
     * Shows the bubbles over the star while it is under.
     *
     * @param t time since the scene began in seconds
     * @return a new pose
     */
    private static StarPose under(double t) {
        StarPose pose = sunk(1).bits(bubbles(t));
        pose.hidden = true;
        return pose;
    }

    /**
     * Shows how the star comes up sooty, coughs and shakes itself clean.
     *
     * @param t time since it began to rise in seconds
     * @return a new pose
     */
    private static StarPose emerge(double t) {
        boolean bob = t > 1.3 && t < 3.3 && t % 0.7 < 0.18;
        double jolt = keys(t, 3.8, 0, 4, 1, 4.9, 1, 5.1, 0) + keys(t, 5.5, 0, 5.6, 1, 6.1, 1, 6.3, 0);
        boolean checks = t > 5.1 && t < 5.5;
        StarPose pose = sunk(keys(t, 0, 1, 1.4, 0)).bend(droop(0.55 * keys(t, 1, 0, 1.4, 1, 3.2, 1, SOOTY, 0)))
                .eyes(bob || jolt > 0.4 ? Eyes.SHUT : t < SOOTY ? Eyes.LOW : Eyes.OPEN, checks ? -1 : 0,
                        t < SOOTY || checks ? 1 : 0);
        pose.surface = t < 1.6;
        pose.y = (float) (-(bob ? 1 : 0) - keys(t, 6.2, 0, 6.4, 1, 6.8, 1, RETURN, 0));
        pose.rot = (float) (Math.sin(t * 36) * 24 * jolt);
        pose.shake = bob ? 0.3F : 0;
        pose.soot = (float) keys(t, 3.9, 1, 5, 0.45, 5.55, 0.45, 6.2, 0);
        if (t < 1.6) {
            return pose.bits(rings(t, 0.5));
        }
        if (bob) {
            return pose.bits(List.of(new Bit(2, 1, COUGH), new Bit(4, 0, COUGH)));
        }
        return pose.bits(fling(t, 3.9, 1)).bits(fling(t, 5.5, 0.7));
    }

    /**
     * Gives the sounds of coming up.
     *
     * @param at when it begins to rise in seconds
     * @return the sounds
     */
    private static List<Cue> coughs(double at) {
        return List.of(new Cue(at + 0.3, Role.SPLASH, 0.6), new Cue(at + 1.45, Role.COUGH, 1),
                new Cue(at + 2.1, Role.COUGH, 0.9), new Cue(at + 2.85, Role.COUGH, 0.8),
                new Cue(at + 3.9, Role.SHAKE, 1), new Cue(at + 5.5, Role.SHAKE, 0.7));
    }

    /**
     * Lets the star fall into the river, stay under for a moment and come back sooty and coughing.
     *
     * @param random source of chance from 0 to 1
     * @return the scene
     */
    static StarScene dive(DoubleSupplier random) {
        double held = lasting(random, 1.2, 4.5);
        double first = rand(random, -2, 2);
        double second = rand(random, -2, 2);
        return new StarScene(Mood.DIVE, (float) (PLUNGE + held + RETURN), t -> diving(t, held, first, second),
                StarGrateScenes.join(List.of(new Cue(2, Role.SPLASH, 1)),
                        every(PLUNGE, PLUNGE + held, () -> 0.45, Role.BUBBLE, 1), coughs(PLUNGE + held)));
    }

    /**
     * Shows the diving star.
     *
     * @param t time since the scene began in seconds
     * @param held how long it stays under in seconds
     * @param first random start of the drift to the side
     * @param second random start of the drift upwards
     * @return a new pose
     */
    private static StarPose diving(double t, double held, double first, double second) {
        double s = t - PLUNGE;
        if (s < 0) {
            return plunge(t);
        }
        if (s >= held) {
            return emerge(s - held);
        }
        double k = keys(s, 0, 0, 0.4, 1, held - 0.4, 1, held, 0);
        return under(t).drift(2.2 * k * Math.sin(s * 1.7 + first), 1.1 * k * Math.sin(s * 2.3 + second));
    }

    /**
     * Lets a sooty star at the grate shake itself clean.
     *
     * @param random source of chance from 0 to 1
     * @return the scene
     */
    static StarScene clean(DoubleSupplier random) {
        return new StarScene(Mood.CLEAN, (float) (RETURN - SOOTY), t -> emerge(t + SOOTY),
                List.of(new Cue(3.9 - SOOTY, Role.SHAKE, 1), new Cue(5.5 - SOOTY, Role.SHAKE, 0.7)));
    }

    /**
     * Lets the star dive, swim about on the river and dive back.
     *
     * @param random source of chance from 0 to 1
     * @return the scene
     */
    static StarScene swim(DoubleSupplier random) {
        double span = lasting(random, 15, 60);
        List<Stroke> path = path(random, span);
        double end = LAUNCH + span;
        List<Cue> burns = new ArrayList<>();
        int n = 0;
        for (double t = 6.2; t < end - 1; t += 2.7) {
            if (noise(n++, 7) > 0.35) {
                burns.add(new Cue(t, Role.HURT, 0.5));
            }
        }
        List<Cue> cues = StarGrateScenes.join(List.of(new Cue(2, Role.SPLASH, 1), new Cue(4.5, Role.SPLASH, 0.6)),
                every(5.2, end - 1, () -> rand(random, 1.3, 2.6), Role.SPLASH, 0.2), burns,
                List.of(new Cue(end - 0.7, Role.SPLASH, 0.8)), coughs(end + 0.4));
        return new StarScene(Mood.SWIM, (float) (11.6 + span), t -> swimming(t, span, path), cues);
    }

    /**
     * Picks a way over the river: every other goal is a front corner, where the star often drifts for a while.
     *
     * @param random source of chance from 0 to 1
     * @param time how long it swims in seconds
     * @return where it is, 20 times a second
     */
    private static List<Stroke> path(DoubleSupplier random, double time) {
        List<Stroke> path = new ArrayList<>();
        boolean front = true;
        double yaw = rand(random, 0, 6.28);
        double speed = 0;
        double drift = 0;
        double[] start = goal(random, true);
        double x = start[0];
        double z = start[1];
        front = false;
        double[] to = goal(random, false);
        for (int i = 0; i <= time * STEPS; i++) {
            if (drift > 0) {
                drift -= 0.05;
            } else if (Math.hypot(to[0] - x, to[1] - z) < 0.9) {
                if (front && random.getAsDouble() < 0.85) {
                    drift = rand(random, 2, 6);
                }
                front = !front;
                to = goal(random, front);
            }
            double want = Math.atan2(x - to[0], to[1] - z);
            double turn = Math.atan2(Math.sin(want - yaw), Math.cos(want - yaw));
            double pace = drift > 0 ? 0.08 : 1.9 * Math.max(0.25, Math.cos(turn / 2));
            speed += (pace - speed) * 0.08;
            yaw += Mth.clamp(turn * 0.12, -0.11, 0.11) * (drift > 0 ? 0.25 : 1);
            x = Mth.clamp(x - Math.sin(yaw) * speed * 0.05, SHORE, FAR_SHORE);
            z = Mth.clamp(z + Math.cos(yaw) * speed * 0.05, SHORE, FAR_SHORE);
            path.add(new Stroke(x, z, yaw, speed / 1.9));
        }
        return path;
    }

    /**
     * Picks a goal on the river.
     *
     * @param random source of chance from 0 to 1
     * @param front whether it is a front corner
     * @return place from the left and depth in the block in pixels
     */
    private static double[] goal(DoubleSupplier random, boolean front) {
        if (!front) {
            return new double[] {rand(random, 4, 12), rand(random, 4.5, 12)};
        }
        double x = random.getAsDouble() < 0.5 ? rand(random, 3.9, 5) : rand(random, 11, 12.1);
        return new double[] {x, rand(random, 3.9, 4.6)};
    }

    /**
     * Shows the swimming star.
     *
     * @param t time since the scene began in seconds
     * @param span how long it swims in seconds
     * @param path the way over the river
     * @return a new pose
     */
    private static StarPose swimming(double t, double span, List<Stroke> path) {
        double end = LAUNCH + span;
        if (t < PLUNGE) {
            return plunge(t);
        }
        if (t > end + 0.4) {
            return emerge(t - end - 0.4);
        }
        if (t < LAUNCH || t > end) {
            return under(t);
        }
        double w = t - LAUNCH;
        double up = keys(w, 0, 0, 0.9, 1, span - 0.9, 1, span, 0);
        int n = Math.min((int) (w * STEPS), path.size() - 2);
        double part = w * STEPS - n;
        Stroke before = path.get(n);
        Stroke after = path.get(n + 1);
        double x = Mth.lerp(part, before.x(), after.x());
        double go = Mth.lerp(part, before.pace(), after.pace());
        double row = swing(w, 0.8, 1) * (0.25 + 0.75 * go);
        double burn = Mth.clamp((w - 1) / (span - 2), 0, 1);
        double beat = w - 2;
        boolean ouch = w > 2 && w < span - 1 && beat % 2.7 < 0.4 && noise(Math.floor(beat / 2.7), 7) > 0.35;
        double calm = ouch ? 0.4 : 1;
        double cramp = ouch ? 35 : 0;
        Stroke first = path.getFirst();
        Stroke last = path.getLast();
        StarPose pose = new StarPose()
                .at(x, RIVER_HEIGHT - 1.7 * (1 - up) + swing(w, 0.6, 0.05), Mth.lerp(part, before.z(), after.z()))
                .win(16 + 4.5 * (x - 8), -16 + 10 * (1 - up) + swing(w, 0.6, 0.5), 1, 0)
                .bend(new double[][] {{-cramp, -cramp}, {row * 32 * calm - cramp, row * 36 * calm - cramp},
                    {swing(w, 1.6, 16) * go * calm - cramp, swing(w, 1.6, 24) * go * calm - cramp},
                    {-row * 32 * calm - cramp, -row * 36 * calm - cramp}})
                .eyes(ouch || w % 2.6 < 0.14 || go < 0.2 && w % 9 < 3 ? Eyes.SHUT : Eyes.OPEN,
                        Math.round(swing(w, 0.2, 1)), 0);
        pose.spray = splash(w, new Fall(0.3, first.x(), first.z(), 16 + 4.5 * (first.x() - 8), 0.7),
                new Fall(span - 0.7, last.x(), last.z(), 16 + 4.5 * (last.x() - 8), 0.7));
        pose.x = (float) (swing(w, 0.25, 1.2) * go);
        pose.rot = (float) (swing(w, 0.25, 10) + (ouch ? swing(w, 9, 8) : 0));
        pose.soot = (float) burn;
        pose.red = ouch ? 0.7F : 0;
        pose.shake = ouch ? 0.4F : 0;
        pose.lie = (float) (Math.PI / 2);
        pose.yaw = (float) Mth.lerp(part, before.yaw(), after.yaw());
        for (int i = 0; up > 0.9 && (ouch || burn > 0.3) && i < FUMES.length; i++) {
            double k = (w * 0.8 + i * 0.33) % 1;
            pose.bits.add(new Bit(FUMES[i], 0, k < 0.5 ? LIGHT_SMOKE : SMOKE, (float) (0.4 + 3 * k)));
        }
        return pose;
    }

    /**
     * Lets the star dive, climb into the pan, sleep there, wake with a fright and fall back.
     *
     * @param random source of chance from 0 to 1
     * @return the scene
     */
    static StarScene bath(DoubleSupplier random) {
        double nap = lasting(random, 12, 70);
        int side = random.getAsDouble() < 0.5 ? -1 : 1;
        List<Spot> spots = spots(random, nap + 2, side);
        List<Cue> snores = every(11.2, 13.6 + nap, () -> rand(random, 2.6, 3.6), Role.SNORE, 1).stream()
                .filter(cue -> !lounge(spots, cue.at() - 10.7).wake()).toList();
        List<Cue> cues = StarGrateScenes.join(
                List.of(new Cue(2, Role.SPLASH, 1), new Cue(4.5, Role.SPLASH, 0.6), new Cue(6.1, Role.RAGE, 0.3),
                        new Cue(7.65, Role.HURT, 0.7), new Cue(8.7, Role.RAGE, 0.3), new Cue(10, Role.CLANK, 0.7)),
                snores, List.of(new Cue(13.95 + nap, Role.SCREAM, 0.5), new Cue(15.72 + nap, Role.SPLASH, 1)),
                coughs(17 + nap));
        return new StarScene(Mood.BATH, (float) (24 + nap), t -> bathing(t, nap, side, spots), cues);
    }

    /**
     * Picks places to lie in the pan.
     *
     * @param random source of chance from 0 to 1
     * @param time how long they have to last in seconds
     * @param side half of the pan, -1 for left or 1 for right
     * @return the places in the order of time
     */
    private static List<Spot> spots(DoubleSupplier random, double time, int side) {
        List<Spot> spots = new ArrayList<>();
        for (double at = 0; at < time; at += rand(random, 5, 12)) {
            spots.add(new Spot(at, 8 + side * rand(random, 2.1, 3.1), rand(random, 6.2, 9.8), rand(random, -40, 40),
                    rand(random, -45, 40), rand(random, -45, 40), !spots.isEmpty() && random.getAsDouble() < 0.3));
        }
        return spots;
    }

    /**
     * Gives how the star lies in the pan, also on the way from one place to the next.
     *
     * @param spots the places in the order of time
     * @param t time in seconds
     * @return the place now, with eyes open only once it lies still
     */
    private static Spot lounge(List<Spot> spots, double t) {
        int i = index(spots, t);
        Spot to = spots.get(i);
        Spot from = spots.get(Math.max(0, i - 1));
        double k = ease(settled(to, t));
        return new Spot(to.at(), Mth.lerp(k, from.x(), to.x()), Mth.lerp(k, from.z(), to.z()),
                Mth.lerp(k, from.turn(), to.turn()), Mth.lerp(k, from.right(), to.right()),
                Mth.lerp(k, from.left(), to.left()), to.wake() && k == 1);
    }

    /**
     * Finds the place the star lies at or moves to.
     *
     * @param spots the places in the order of time
     * @param t time since the scene began in seconds
     * @return number of the place
     */
    private static int index(List<Spot> spots, double t) {
        int i = 0;
        while (i + 1 < spots.size() && spots.get(i + 1).at() <= t) {
            i++;
        }
        return i;
    }

    /**
     * Gives how far the star has moved to a place.
     *
     * @param spot the place
     * @param t time since the scene began in seconds
     * @return share of the way, 0 to 1
     */
    private static double settled(Spot spot, double t) {
        return Mth.clamp((t - spot.at()) / 1.1, 0, 1);
    }

    /**
     * Shows the star on its way into the pan, in it and back.
     *
     * @param t time since the scene began in seconds
     * @param nap how much longer than the shortest scene it lasts in seconds
     * @param side half of the pan, -1 for left or 1 for right
     * @param spots the places in the order of time
     * @return a new pose
     */
    private static StarPose bathing(double t, double nap, int side, List<Spot> spots) {
        if (t < PLUNGE) {
            return plunge(t);
        }
        double s = t - LAUNCH;
        double w = s < 7.5 ? s : Math.max(7.5, s - nap);
        if (w > 12.8) {
            return emerge(w - 12.8);
        }
        double edge = 8 + 4.2 * side;
        double window = 20 + 12.5 * side;
        Spray spray = splash(w, new Fall(0.3, edge, FRONT, window, 0.7), new Fall(11.52, edge, FRONT, window, 1.2));
        if (t < LAUNCH || w > 11.55) {
            StarPose pose = under(t);
            pose.spray = spray;
            return pose;
        }
        double climb = keys(w, 1.7, 0, 2, 0.2, 2.3, 0.2, 2.6, 0.42, 2.9, 0.42, 3.2, 0.64, 3.4, 0.64, 3.7, 0.36, 4.2,
                0.36, 4.5, 0.62, 4.7, 0.62, 5.1, 1);
        double leave = keys(w, 10.4, 0, 11, 1);
        double fall = Mth.square(Mth.clamp((w - 11) / 0.6, 0, 1));
        double drop = Mth.square(Mth.clamp((w - 5.5) / 0.3, 0, 1)) * (1 - leave);
        double rest = keys(w, 6.2, 0, 7, 1, 9.6, 1, 9.9, 0);
        double inside = keys(w, 5.1, 0, 5.6, 1) * (1 - leave);
        int busy = w > 1.6 && w < 5.2 ? 1 : 0;
        double tug = swing(w, 1.7, 1) * busy;
        boolean slip = w > 3.4 && w < 3.9;
        double plop = w > 5.8 && w < 6.3 ? Math.sin((w - 5.8) * 2 * Math.PI) * 1.2 : 0;
        double sink = 1 - keys(w, 0, 0, 0.9, 1);
        boolean fright = w > 9.7 && w < 10.4;
        int spread = fright ? 30 : 0;
        double y = w < 5.1 ? RIVER_HEIGHT - 1.7 * sink + 7.4 * climb : 13.43 - (w < 11 ? 3.7 * drop : 9 * fall);
        double lounging = s - 6.5;
        Spot spot = lounge(spots, lounging);
        int index = index(spots, lounging);
        double roll = index == 0 ? 0 : Math.sin(ease(settled(spots.get(index), lounging)) * Math.PI);
        double breath = swing(s, 0.4, 8);
        StarPose pose = new StarPose().at(edge + (spot.x() - edge) * inside, y, FRONT + (spot.z() - FRONT) * inside)
                .win(window + (1.8 * (spot.x() - 8) - 12.5 * side) * inside,
                        -16 + 10 * sink - 21 * climb + (w < 11 ? 3 * drop : 34 * fall), 1 - 0.3 * inside,
                        w > 5.75 && w < 10.5 ? 33 : 0)
                .bend(new double[][] {{0, 0},
                    {-55 * busy * (0.5 + tug / 2) - spread + (breath + spot.right()) * rest,
                        -30 * busy * (0.5 + tug / 2) + 14 * rest},
                    {tug * 20, tug * 20},
                    {55 * busy * (0.5 - tug / 2) + spread - (breath + spot.left()) * rest,
                        30 * busy * (0.5 - tug / 2) - 14 * rest}})
                .reach(1 + 0.15 * busy, 1 + 0.15 * busy, 1, 1 + 0.15 * busy)
                .eyes(bathEyes(slip || w > 11, rest > 0.5, spot.wake(), busy > 0),
                        fright ? Math.round(swing(w, 2.5, 1)) : 0, w > 0.9 && w < 1.7 ? -1 : 0);
        pose.spray = spray;
        pose.y = (float) (swing(s, 0.4, 0.4) * rest - plop - 1.2 * roll * rest);
        pose.rot = (float) (spot.turn() * rest + tug * 9 + (slip ? swing(w, 9, 14) : 0) + 200 * fall);
        pose.shake = slip ? 0.35F : fright ? 0.3F : 0;
        pose.soot = (float) (0.3 * keys(w, 1, 0, 5, 1));
        pose.red = 0.3F * busy;
        pose.lie = (float) (Math.PI / 2 - 0.75 * keys(w, 1.4, 0, 1.8, 1, 5.2, 1, 5.8, 0));
        if (rest > 0.5) {
            for (int i = 0; i < 2; i++) {
                double k = (s * 0.4 + i * 0.5) % 1;
                pose.bits.add(new Bit(i == 0 ? -1 : 2, 0, LIGHT_SMOKE, (float) (0.4 + 2.5 * k)));
            }
        } else if (slip) {
            pose.bits.add(new Bit(-4, 2, SWEAT, 0.8F));
            pose.bits.add(new Bit(4, 1, SWEAT, 1.2F));
        }
        return pose;
    }

    /**
     * Gives the eyes of the star in the pan.
     *
     * @param shut whether something closes its eyes
     * @param rests whether it lies
     * @param wake whether it is awake
     * @param busy whether it climbs
     * @return which halves show
     */
    private static Eyes bathEyes(boolean shut, boolean rests, boolean wake, boolean busy) {
        if (shut) {
            return Eyes.SHUT;
        }
        if (rests) {
            return wake ? Eyes.LOW : Eyes.SHUT;
        }
        return busy ? Eyes.HIGH : Eyes.OPEN;
    }

    /**
     * Gives how long the leap out of the pan or the river takes when there is time.
     *
     * @param from how the star looks before
     * @return seconds, 0 if it is under or at the grate
     */
    static float leap(StarPose from) {
        if (from.hidden || from.win == null) {
            return 0;
        }
        return (float) (from.at[1] > PAN_HEIGHT ? LEAP_FROM_PAN : LEAP_FROM_RIVER);
    }

    /**
     * Lets the star leap into the river in fright and come up at the grate.
     *
     * @param from how it looks before
     * @param leap how long the leap takes in seconds, 0 without one
     * @return the scene
     */
    static StarScene flee(StarPose from, float leap) {
        boolean pan = from.at[1] > PAN_HEIGHT;
        double hit = leap == 0 ? 0.08 : leap * (pan ? 0.6 / LEAP_FROM_PAN : 0.08 / LEAP_FROM_RIVER);
        return new StarScene(Mood.FLEE, (float) (leap + RISE), t -> fleeing(t, from, leap, hit),
                List.of(new Cue(0, Role.SCREAM, 0.8), new Cue(hit, Role.SPLASH, 1)));
    }

    /**
     * Shows the fleeing star.
     *
     * @param t time since the scene began in seconds
     * @param from how it looks before
     * @param leap how long the leap takes in seconds
     * @param hit when it hits the river in seconds
     * @return a new pose
     */
    private static StarPose fleeing(double t, StarPose from, double leap, double hit) {
        int side = from.at[0] > 8 ? 1 : -1;
        boolean pan = from.at[1] > PAN_HEIGHT;
        double edge = 8 + 4.2 * side;
        double window = 20 + 12.5 * side;
        Spray spray = null;
        if (leap > 0) {
            spray = splash(t, pan ? new Fall(hit, edge, FRONT, window, 1.2)
                    : new Fall(hit, from.at[0], from.at[2], from.win[0], 0.8));
        }
        StarPose pose;
        double up = Mth.clamp((t - leap - 0.1) / 0.45, 0, 1);
        if (t < leap) {
            pose = leaping(t / leap, from, pan, edge, window);
        } else if (up > 0) {
            double deep = from.win != null || from.hidden ? 1 : Math.max(from.deep, 0.4);
            pose = sunk((1 - ease(up)) * deep)
                    .bend(new double[][] {{0, 0}, {-40 * (1 - up), -30}, {0, 0}, {40 * (1 - up), 30}})
                    .bits(rings(t, leap + 0.1));
            pose.soot = 1;
            pose.shake = 0.4F;
        } else {
            pose = under(t);
        }
        pose.spray = spray;
        return pose;
    }

    /**
     * Shows the star in the air.
     *
     * @param k share of the leap, 0 to 1
     * @param from how it looks before
     * @param pan whether it leaps out of the pan
     * @param edge place of the splash in the block from the left in pixels
     * @param window distance of the splash from the slot in the window in pixels
     * @return a new pose
     */
    private static StarPose leaping(double k, StarPose from, boolean pan, double edge, double window) {
        double high = from.at[1];
        double y = pan ? high + (18.9 * k - 24.2 * k * k) * (high - 4.4) / 5.3 : high - 2.2 * k * k;
        double out = pan ? ease(Mth.clamp((k - 0.12) / 0.4, 0, 1)) : 0;
        StarPose pose = new StarPose().at(Mth.lerp(out, from.at[0], edge), y, Mth.lerp(out, from.at[2], FRONT))
                .bend(new double[][] {{0, 0}, {-50, -35}, {0, 0}, {50, 35}}).reach(1.2, 1.2, 1.2, 1.2)
                .eyes(Eyes.OPEN, 0, -1)
                .win(Mth.lerp(out, from.win[0], window), from.win[1] - (y - high) * 2.84,
                        Mth.lerp(out, from.win[2], 1), pan && k < 0.12 ? from.win[3] : 0);
        pose.lie = from.lie;
        pose.yaw = from.yaw;
        pose.rot = (float) (-300 * k * k * (pan ? 1 : 0.3));
        pose.shake = 0.5F;
        pose.soot = (float) (from.soot + (1 - from.soot) * k);
        return pose;
    }
}
