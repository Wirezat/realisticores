package de.wirezat.realisticores.client.machine;

import static de.wirezat.realisticores.client.machine.StarMotion.ball;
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
import de.wirezat.realisticores.client.machine.StarScene.Cue;
import de.wirezat.realisticores.client.machine.StarScene.Mood;
import de.wirezat.realisticores.client.machine.StarVoice.Role;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleSupplier;
import net.minecraft.util.Mth;

/** What the captive nether star does at its grate, and how it suffers while the forge runs. */
final class StarGrateScenes {
    static final List<Cue> TOIL_CUES = List.of(new Cue(0.02, Role.HURT, 0.7), new Cue(0.09, Role.HURT, 0.5),
            new Cue(0.17, Role.MOPE, 0.6), new Cue(0.235, Role.HURT, 0.8), new Cue(0.27, Role.SCREAM, 1),
            new Cue(0.34, Role.SCREAM, 0.9), new Cue(0.41, Role.SCREAM, 1), new Cue(0.48, Role.SCREAM, 0.8),
            new Cue(0.6, Role.MOPE, 0.6), new Cue(0.72, Role.MOPE, 0.5), new Cue(0.82, Role.MOPE, 0.4),
            new Cue(0.89, Role.SHAKE, 1));
    static final List<Cue> TOIL_SHOCK_CUES = join(List.of(new Cue(0.17, Role.SCREAM, 1)),
            every(0.17, 0.255, () -> 0.016, Role.ZAP, 0.9));

    private static final int WHITE = 0xFFFFFF;
    private static final int GOLD = 0xFFD23A;
    private static final int RED = 0xFF4A34;
    private static final int PALE = 0xFFE3D6;
    private static final int TEAR = 0x8FD8FF;
    private static final int STEAM = 0xB9C4CC;
    private static final int LIGHT_SMOKE = 0xC9C2C4;
    private static final int SMOKE = 0x8D868A;
    private static final int SOOT = 0x5B5055;
    private static final double[] COLUMNS = {-1.9, 0, 2, 4};
    private static final double[] ROWS = {0, 1.9};
    private static final double[] SHOCK_TIPS = {40, -35, 0, 30};
    private static final int[] SMOKE_PLACES = {-5, -2, 0, 2, 4, 1};
    private static final int[] PANT_PLACES = {-4, 1, 4};
    private static final int[] GLANCES = {0, -1, 0, 1};
    private static final double[][] DRAG = {{62, 30}, {0, 0}, {-62, -30}, {-125, -35}};
    private static final int[] HEAT = {WHITE, 0xFDFFA8, 0xC6EAFF};

    private StarGrateScenes() {
    }

    /** Small things the star does while it stands or after a walk. */
    private enum Habit {
        PEEK, UP, SNIFF, SCRATCH;

        /**
         * Picks a habit.
         *
         * @param random source of chance from 0 to 1
         * @return the habit
         */
        private static Habit any(DoubleSupplier random) {
            return values()[(int) rand(random, 0, values().length)];
        }
    }

    /**
     * One way along the grate.
     *
     * @param from start, as steps to the right and upwards from the middle of the cage in block pixels
     * @param to end
     * @param start when it sets off in seconds
     * @param end when it arrives
     * @param done when the rest after it is over
     * @param habit what the star does in the rest
     */
    private record Leg(double[] from, double[] to, double start, double end, double done, Habit habit) {
    }

    /**
     * Joins sounds.
     *
     * @param first sounds
     * @param more further sounds
     * @return all of them
     */
    @SafeVarargs
    static List<Cue> join(List<Cue> first, List<Cue>... more) {
        List<Cue> all = new ArrayList<>(first);
        for (List<Cue> cues : more) {
            all.addAll(cues);
        }
        return List.copyOf(all);
    }

    /**
     * Picks a place at the grate.
     *
     * @param random source of chance from 0 to 1
     * @return steps to the right and upwards from the middle of the cage in block pixels
     */
    static double[] anywhere(DoubleSupplier random) {
        return new double[] {
            COLUMNS[(int) rand(random, 0, COLUMNS.length)] + rand(random, -0.25, 0.25),
            ROWS[(int) rand(random, 0, ROWS.length)] + rand(random, -0.25, 0.25)};
    }

    /**
     * Lets the star stand, breathe and do one small thing.
     *
     * @param random source of chance from 0 to 1
     * @return the scene
     */
    static StarScene stand(DoubleSupplier random) {
        double time = rand(random, 8, 15);
        Habit habit = Habit.any(random);
        double at = rand(random, 2.5, time - 3);
        List<Cue> cues = List.of();
        if (habit == Habit.SNIFF) {
            cues = List.of(new Cue(at + 0.3, Role.SNIFF, 0.7));
        } else if (random.getAsDouble() < 0.2) {
            cues = List.of(new Cue(at, Role.MOPE, 0.35));
        }
        return new StarScene(Mood.STAND, (float) time, t -> standing(t, habit, at), cues);
    }

    /**
     * Shows the standing star.
     *
     * @param t time since the scene began in seconds
     * @param habit the small thing it does
     * @param at when it does it in seconds
     * @return a new pose
     */
    private static StarPose standing(double t, Habit habit, double at) {
        double breath = swing(t, 0.28, 1);
        double act = keys(t, at, 0, at + 0.4, 1, at + 1.5, 1, at + 2, 0);
        double peek = habit == Habit.PEEK ? act : 0;
        double up = habit == Habit.UP ? act : 0;
        double sniff = habit == Habit.SNIFF ? act : 0;
        double scratch = habit == Habit.SCRATCH ? act : 0;
        double rub = swing(t, 5, 22) * scratch;
        StarPose pose = new StarPose();
        pose.touch = peek > 0.7 || sniff > 0.7;
        pose.x = (float) peek;
        pose.y = (float) (0.25 * breath - up + 0.8 * sniff);
        pose.rot = (float) (7 * peek + rub / 6);
        pose.size = (float) (1 + 0.015 * breath);
        pose.bend(new double[][] {{0, 3 * breath}, {8 - 3 * breath - 30 * up, 10}, {0, 0},
            {-8 + 3 * breath + 30 * up + (60 + rub) * scratch, -10 + (70 + rub) * scratch}});
        Eyes eyes = t % 3.7 < 0.14 || scratch > 0.6 ? Eyes.SHUT : sniff > 0.5 ? Eyes.LOW : Eyes.OPEN;
        if (act > 0.3) {
            return pose.eyes(eyes, peek > 0 ? 1 : 0, up > 0 ? -1 : sniff > 0 ? 1 : 0);
        }
        return pose.eyes(eyes, GLANCES[(int) (t / 2.7) % 4], 0);
    }

    /**
     * Lets the star walk or climb one or two ways along the grate.
     *
     * @param random source of chance from 0 to 1
     * @param home where it starts, as steps to the right and upwards from the middle of the cage in block pixels
     * @return the scene
     */
    static StarScene walk(DoubleSupplier random, float[] home) {
        List<Leg> legs = new ArrayList<>();
        double[] at = {home[0], home[1]};
        double t = 0.3;
        int count = random.getAsDouble() < 0.3 ? 2 : 1;
        for (int i = 0; i < count; i++) {
            double[] to = anywhere(random);
            for (int n = 0; n < 9 && Math.abs(to[0] - at[0]) < 1.8; n++) {
                to = anywhere(random);
            }
            double end = t + Math.hypot(to[0] - at[0], to[1] - at[1]) / rand(random, 0.9, 1.4);
            double done = end + rand(random, 2.5, 4.5);
            legs.add(new Leg(at, to, t, end, done, Habit.any(random)));
            at = to;
            t = done;
        }
        List<Cue> cues = legs.stream().filter(leg -> leg.habit() == Habit.SNIFF)
                .map(leg -> new Cue(leg.end() + 0.35 * (leg.done() - leg.end()), Role.SNIFF, 0.7)).toList();
        return new StarScene(Mood.WALK, (float) (t + 0.3), s -> walking(s, legs), cues);
    }

    /**
     * Shows the walking star.
     *
     * @param t time since the scene began in seconds
     * @param legs the ways
     * @return a new pose
     */
    private static StarPose walking(double t, List<Leg> legs) {
        Leg leg = legs.stream().filter(l -> t < l.done()).findFirst().orElse(legs.getLast());
        double k = Mth.clamp((t - leg.start()) / (leg.end() - leg.start()), 0, 1);
        double dx = leg.to()[0] - leg.from()[0];
        double dy = leg.to()[1] - leg.from()[1];
        double way = Math.signum(dx);
        double go = k > 0 && k < 1 ? Math.min(1, Math.min(k * 6, (1 - k) * 6)) : 0;
        double step = swing(t, 1.3, 1) * go;
        double climbs = Mth.clamp(Math.abs(dy) / (Math.abs(dx) + 0.01), 0, 1);
        double q = Mth.clamp((t - leg.end()) / (leg.done() - leg.end()), 0, 1);
        double act = q > 0 && q < 1 ? Math.min(1, Math.min(Math.max(0, q - 0.25) * 7, (1 - q) * 5)) : 0;
        double peek = leg.habit() == Habit.PEEK ? act : 0;
        double up = leg.habit() == Habit.UP ? act : 0;
        double sniff = leg.habit() == Habit.SNIFF ? act : 0;
        double scratch = leg.habit() == Habit.SCRATCH ? act : 0;
        double rub = swing(t, 6, 25) * scratch;
        double run = 50 * (1 - climbs) * go;
        double climb = climbs * go;
        StarPose pose = new StarPose();
        pose.touch = peek > 0.7 || sniff > 0.7 || go > 0.9 && climbs > 0.4;
        pose.roam = new float[] {(float) (leg.from()[0] + dx * k), (float) (leg.from()[1] + dy * k)};
        pose.x = (float) (way * 1.2 * peek);
        pose.y = (float) (-Math.abs(step) * 1.3 - up + sniff);
        pose.rot = (float) (way * 7 * go + step * 5 + way * 9 * peek + 4 * rub / 25);
        pose.size = (float) (1 + 0.08 * peek);
        pose.bars = (float) (way * 0.5 * peek * swing(t, 3, 1));
        pose.bend(new double[][] {{-way * 14 * go + step * 8, -way * 16 * go},
            {run - climb * (45 - 35 * step) + step * 24 - 40 * up,
                run * 0.4 - climb * (30 - 25 * step) + step * 18 - 25 * up},
            {-step * 30, -step * 26},
            {-run + climb * (45 + 35 * step) + step * 24 + 40 * up + (60 + rub) * scratch,
                -run * 0.4 + climb * (30 + 25 * step) + step * 18 + 25 * up + (70 + rub) * scratch}});
        Eyes eyes = t % 2.3 < 0.13 || scratch > 0.6 ? Eyes.SHUT : sniff > 0.5 ? Eyes.LOW : Eyes.OPEN;
        if (go > 0) {
            return pose.eyes(eyes, way, -Math.round(Mth.clamp(dy, -1, 1) * 0.8));
        }
        double side = peek > 0 ? way : up > 0 || sniff > 0 ? 0 : Math.round(swing(t, 0.6, 1));
        return pose.eyes(eyes, side, up > 0 ? -1 : sniff > 0 ? 1 : 0);
    }

    /**
     * Lets the star hang its spikes and weep.
     *
     * @param random source of chance from 0 to 1
     * @return the scene
     */
    static StarScene sad(DoubleSupplier random) {
        double time = lasting(random, 6, 20);
        return new StarScene(Mood.SAD, (float) time, t -> weeping(t, time),
                every(1, time - 1.6, () -> 3.4, Role.MOPE, 0.7));
    }

    /**
     * Shows the weeping star.
     *
     * @param t time since the scene began in seconds
     * @param end when the scene ends in seconds
     * @return a new pose
     */
    private static StarPose weeping(double t, double end) {
        double k = keys(t, 0, 0, 1, 1, end - 0.6, 1, end, 0);
        double p = t < 2 || t > end - 1.6 ? -1 : (t - 2) % 3.4;
        StarPose pose = new StarPose().drift(-0.8 * k, -0.5 * k).bend(droop(k))
                .reach(1 + 0.3 * k, 1 + 0.3 * k, 1, 1 + 0.3 * k)
                .eyes(k > 0.5 ? Eyes.LOW : Eyes.OPEN, 0, k > 0.5 ? 1 : 0);
        pose.y = (float) (0.8 * k);
        pose.dim = (float) (0.35 * k);
        if (p > 0 && p < 1) {
            pose.bits.add(new Bit(-1, 2 + 7 * p, TEAR));
        } else if (p > 1 && p < 1.6) {
            pose.bits.add(new Bit(-1 - p, 8 - 6 * (p - 1), STEAM));
            pose.bits.add(new Bit(p * 0.5, 7 - 7 * (p - 1), STEAM));
        }
        return pose;
    }

    /**
     * Lets the star shake the grate, ram it, hop with pain and slump.
     *
     * @param random source of chance from 0 to 1
     * @return the scene
     */
    static StarScene rage(DoubleSupplier random) {
        double more = lasting(random, 0, 7);
        double turn = rand(random, 0, 6);
        List<Cue> cues = join(every(0.4, 2.7 + more, () -> rand(random, 1.1, 1.9), Role.RAGE, 0.8),
                every(1.25, 3 + more, () -> 0.625, Role.CLANK, 0.8),
                List.of(new Cue(more + 4.7, Role.RAGE, 1), new Cue(more + 6.5, Role.RAM, 1),
                        new Cue(more + 6.55, Role.SCREAM, 1)),
                every(more + 7.3, more + 10.4, () -> 0.95, Role.HURT, 0.7),
                List.of(new Cue(more + 12, Role.MOPE, 0.5)));
        return new StarScene(Mood.RAGE, (float) (15.4 + more), t -> raging(t, more, turn), cues);
    }

    /**
     * Shows the raging star.
     *
     * @param s time since the scene began in seconds
     * @param more how much longer than the shortest scene it lasts in seconds
     * @param turn random start of its wandering
     * @return a new pose
     */
    private static StarPose raging(double s, double more, double turn) {
        double t = s < 2.5 ? s : Math.max(2.5, s - more);
        double storm = keys(t, 0.2, 0, 0.9, 1, 2.9, 1, 4.4, 0);
        double wild = keys(t, 0, 0, 0.5, 0.5, 3.4, 1.2, 3.6, 0);
        double pant = keys(t, 3.6, 0, 3.8, 1, 4.5, 1, 4.7, 0);
        double load = keys(t, 4.6, 0, 6.1, 1, 6.35, 1, 6.45, 0);
        double slam = keys(t, 6.38, 0, 6.5, 1, 6.95, 1, 7.4, 0);
        double hurt = keys(t, 6.9, 0, 7.4, 1, 14.2, 1, 15.4, 0);
        double slide = keys(t, 10.4, 0, 11.6, 1, 14.2, 1, 15.4, 0);
        double ache = keys(t, 7.1, 0, 7.4, 1, 10, 1, 10.5, 0);
        double beatHop = (t - 7.1) * 2.1;
        double hop = Math.abs(Math.sin(beatHop * Math.PI)) * ache;
        double lean = -Math.cos(beatHop * Math.PI) * ache;
        double jolt = Math.sin(s * 34) * wild;
        double knock = wild > 0.3 ? Math.max(0, 1 - s * 1.6 % 1 * 5) : 0;
        double side = (int) (s * 1.6) % 2 == 1 ? 1 : -1;
        double after = t - 6.5;
        double rock = after > 0 && after < 1.2 ? Math.sin(after * 45) * (1.2 - after) * 2.2 : 0;
        double limb = t % 1.3 < 0.14 ? hurt : 0;
        double curl = load * (1 - slam);
        double gasp = swing(t, 1.7, 8) * pant;
        double[][] hang = droop(slide * 0.8);
        double reach = 1 + 0.2 * wild + 0.3 * slam - 0.12 * load - 0.14 * ache;
        StarPose pose = new StarPose().at(7, 3.7 - 0.1 * load, 1.3 + 0.42 * load).reach(reach, reach, reach, reach)
                .drift((1.5 * Math.sin(s * 1.9 + turn) + 0.9 * Math.sin(s * 1.1 - turn)) * storm + 1.1 * lean,
                        (0.5 + 0.7 * Math.sin(s * 1.3 + 2 * turn)) * storm)
                .bend(new double[][] {
                    {hang[0][0] + 75 * curl + ache * 25, hang[0][1] + 85 * curl + ache * 35},
                    {hang[1][0] + 75 * curl + gasp + ache * 70, hang[1][1] + 85 * curl + ache * 75},
                    {hang[2][0] + 75 * curl - ache * 30 * lean, hang[2][1] + 85 * curl - ache * 35 * lean},
                    {hang[3][0] + 75 * curl - 30 * limb + gasp - ache * 70,
                        hang[3][1] + 85 * curl - 45 * limb - ache * 75}});
        pose.touch = knock > 0.6 || slam > 0.8;
        pose.x = (float) (1.2 * jolt + side * 1.8 * knock + 3 * lean);
        pose.y = (float) (1.2 * load + slide + 0.8 * ache - 3.6 * hop + swing(t, 1.7, 0.5) * pant);
        pose.rot = (float) (7 * jolt + swing(t, 0.9, 9) * slide * (t < 12.6 ? 1 : 0) + 13 * lean);
        pose.size = (float) (1 - 0.22 * load + 0.22 * slam);
        pose.red = (float) Math.min(1, 0.55 * wild + 0.25 * pant + load + 0.8 * slam);
        pose.hot = (float) (Math.sin(t * 40) > 0 ? Math.max(0, load - 0.5) : 0);
        pose.dim = (float) (0.35 * slide);
        pose.shake = (float) (0.25 * load + (load > 0.8 ? 0.35 : 0));
        pose.bars = (float) (jolt + side * 1.6 * knock + rock);
        pose.push = (float) (0.12 * knock + 0.55 * slam * (after < 0.5 ? 1 : 0.4));
        pose.eyes(rageEyes(t, slam, hurt, ache, pant), hurt > 0.5 && t > 12 ? t % 2 < 1 ? -1 : 1 : 0,
                hurt > 0.5 && ache < 0.3 ? 1 : 0);
        for (int i = 0; after > 0 && after < 0.55 && i < 14; i++) {
            double angle = i * 2 * Math.PI / 14;
            double far = 5 + 6 * after / 0.55;
            pose.bits.add(new Bit(Math.round(Math.cos(angle) * far), Math.round(Math.sin(angle) * far),
                    i % 2 == 1 ? WHITE : GOLD));
        }
        if (knock > 0.4) {
            pose.bits.add(new Bit(side * 7, -3, WHITE));
            pose.bits.add(new Bit(side * 8, 0, GOLD));
            pose.bits.add(new Bit(side * 7, 3, WHITE));
        }
        if (ache > 0.3) {
            double fall = 3 * (beatHop % 1);
            pose.bits.add(new Bit(lean > 0 ? -7 : 7, -6 - fall, TEAR));
            pose.bits.add(new Bit(lean > 0 ? -5 : 5, -8 - fall, TEAR));
        }
        for (int i = 0; hurt > 0.3 && t < 13 && i < 3; i++) {
            double k = (t * 0.6 + i * 0.33) % 1;
            pose.bits.add(new Bit(PANT_PLACES[i], -3 - 7 * k, k < 0.5 ? LIGHT_SMOKE : SMOKE));
        }
        return pose;
    }

    /**
     * Gives the eyes of the raging star.
     *
     * @param t time since the scene began in seconds
     * @param slam strength of the blow, 0 to 1
     * @param hurt strength of the pain, 0 to 1
     * @param ache strength of the hopping, 0 to 1
     * @param pant strength of the panting, 0 to 1
     * @return which halves show
     */
    private static Eyes rageEyes(double t, double slam, double hurt, double ache, double pant) {
        if (slam > 0.4) {
            return Eyes.SHUT;
        }
        if (hurt > 0.4) {
            boolean shut = ache > 0.3 ? t % 1.5 > 0.35 : t < 11.6 || t % 1.6 < 0.3;
            return shut ? Eyes.SHUT : Eyes.LOW;
        }
        return pant > 0.5 ? Eyes.LOW : Eyes.HIGH;
    }

    /**
     * Lets the star get sooty and shake itself clean.
     *
     * @param random source of chance from 0 to 1
     * @return the scene
     */
    static StarScene disgust(DoubleSupplier random) {
        return new StarScene(Mood.DISGUST, 7.4F, StarGrateScenes::shuddering,
                List.of(new Cue(0.8, Role.COUGH, 0.7), new Cue(1.7, Role.SHAKE, 1), new Cue(3.6, Role.MOPE, 0.4),
                        new Cue(5.1, Role.SHAKE, 1)));
    }

    /**
     * Shows the disgusted star.
     *
     * @param t time since the scene began in seconds
     * @return a new pose
     */
    private static StarPose shuddering(double t) {
        double jolt = keys(t, 1.6, 0, 1.8, 1, 2.9, 1, 3.1, 0) + keys(t, 5, 0, 5.2, 1, 6.3, 1, 6.5, 0);
        double wilt = keys(t, 3.3, 0, 3.6, 1, 4.6, 1, 5, 0);
        boolean early = t < 1.6;
        StarPose pose = new StarPose()
                .eyes(jolt > 0.4 || t % 1.7 < 0.15 ? Eyes.SHUT : Eyes.LOW, early ? t % 1.2 < 0.6 ? 1 : -1 : 0,
                        wilt > 0.5 ? 1 : 0)
                .bend(new double[][] {{0, 0},
                    {early ? swing(t, 3, 18) : 25 * wilt, early ? swing(t, 3, 30) : 25 * wilt}, {0, 0},
                    {-25 * wilt, -25 * wilt}})
                .bits(fling(t, 1.7, 1.3)).bits(fling(t, 5.1, 1.3));
        pose.rot = (float) (Math.sin(t * 36) * 24 * jolt);
        pose.soot = (float) keys(t, 0, 0, 0.8, 1, 1.8, 1, 3, 0.55, 4.4, 1, 5.2, 1, 6.4, 0);
        pose.y = (float) (1.5 * wilt);
        return pose;
    }

    /**
     * Lets the star hang limp with a twitching spike.
     *
     * @param random source of chance from 0 to 1
     * @return the scene
     */
    static StarScene tired(DoubleSupplier random) {
        double time = lasting(random, 6, 25);
        return new StarScene(Mood.TIRED, (float) time, StarGrateScenes::hanging,
                every(1, time - 1, () -> rand(random, 2.6, 4.2), Role.MOPE, 0.4));
    }

    /**
     * Shows the tired star.
     *
     * @param t time since the scene began in seconds
     * @return a new pose
     */
    private static StarPose hanging(double t) {
        int jerk = t % 1.9 < 0.16 ? 1 : 0;
        double[][] bend = droop(0.9);
        bend[1][0] -= 35 * jerk;
        bend[1][1] -= 40 * jerk;
        StarPose pose = new StarPose().bend(bend).reach(1.3, 1.3, 1, 1.3)
                .eyes(t % 2.4 < 1.7 ? Eyes.SHUT : Eyes.LOW, 0, 1);
        pose.y = (float) (0.7 + swing(t, 0.5, 0.3));
        pose.rot = -9 + jerk * 3;
        pose.dim = 0.5F;
        return pose;
    }

    /**
     * Lets the star hop and wave along the grate.
     *
     * @param random source of chance from 0 to 1
     * @return the scene
     */
    static StarScene joy(DoubleSupplier random) {
        double more = lasting(random, 0, 9);
        double turn = rand(random, 0, 6);
        return new StarScene(Mood.JOY, (float) (6 + more), t -> rejoicing(t, more, turn),
                join(every(0.7, 4.4 + more, () -> rand(random, 1.1, 2), Role.HAPPY, 0.7),
                        List.of(new Cue(more + 5, Role.MOPE, 0.5))));
    }

    /**
     * Shows the happy star.
     *
     * @param s time since the scene began in seconds
     * @param more how much longer than the shortest scene it lasts in seconds
     * @param turn random start of its wandering
     * @return a new pose
     */
    private static StarPose rejoicing(double s, double more, double turn) {
        double t = s < 3 ? s : Math.max(3, s - more);
        double up = keys(t, 0.5, 0, 0.8, 1, 4.6, 1, 5.1, 0);
        double gone = keys(t, 4.8, 0, 5.6, 1);
        double wag = swing(s, 3, 30) * up;
        double[][] bend = droop(gone);
        double[][] wave = {{wag * 0.4, wag * 0.5}, {(-35 + wag) * up, (-25 + wag) * up}, {wag * 0.3, wag * 0.4},
            {(35 + wag) * up, (25 + wag) * up}};
        for (int spike = 0; spike < bend.length; spike++) {
            bend[spike][0] += wave[spike][0];
            bend[spike][1] += wave[spike][1];
        }
        StarPose pose = new StarPose().bend(bend)
                .drift((1.6 * Math.sin(s * 1.2 + turn) + Math.sin(s * 0.7 - turn)) * up, 0.5 * up)
                .reach(1 + 0.15 * up, 1 + 0.15 * up, 1, 1 + 0.15 * up)
                .eyes(t < 0.5 || gone > 0.6 ? Eyes.LOW : s % 1.4 < 0.12 ? Eyes.SHUT : Eyes.OPEN,
                        t < 0.5 ? 0 : Math.round(Math.sin(s * 1.1) * up), gone > 0.6 ? 1 : 0);
        pose.touch = t > 1.6 && up > 0.9;
        pose.y = (float) (-Math.abs(swing(s, 1.5, 2.4)) * up + 0.8 * gone);
        pose.rot = (float) (wag * 0.2);
        pose.hot = (float) (0.12 * up);
        pose.dim = (float) (0.4 * gone);
        return pose;
    }

    /**
     * Lets the star stick to the charged grate, fly off, lie there charred and shake itself clean.
     *
     * @param random source of chance from 0 to 1
     * @return the scene
     */
    static StarScene shock(DoubleSupplier random) {
        return new StarScene(Mood.SHOCK, 11.5F, StarGrateScenes::shocked,
                join(List.of(new Cue(0, Role.SCREAM, 1), new Cue(0.95, Role.SCREAM, 1), new Cue(1.9, Role.SCREAM, 1)),
                        every(0, 3, () -> 0.16, Role.ZAP, 0.9),
                        List.of(new Cue(3, Role.RAM, 0.7), new Cue(3.05, Role.HURT, 1), new Cue(4.6, Role.MOPE, 0.6),
                                new Cue(7.05, Role.COUGH, 1), new Cue(7.55, Role.COUGH, 0.9),
                                new Cue(8.5, Role.SHAKE, 1), new Cue(10.2, Role.SHAKE, 0.7))));
    }

    /**
     * Shows the star during and after a shock.
     *
     * @param t time since the scene began in seconds
     * @return a new pose
     */
    private static StarPose shocked(double t) {
        boolean grip = t < 3;
        double surge = grip ? Math.max(0.72, Math.abs(Math.cos((t - 0.2) * Math.PI / 0.9))) : 0;
        double thrown = keys(t, 3, 0, 3.25, 1, 8.4, 1, 9.6, 0);
        double flight = Mth.clamp((t - 3) / 0.7, 0, 1);
        double down = keys(t, 3.3, 0, 3.8, 1, 7.2, 1, 7.8, 0);
        int twitch = t > 3.8 && t < 7 && t % 1.1 < 0.2 ? 1 : 0;
        int cough = t > 7 && t < 8.2 && t % 0.5 < 0.16 ? 1 : 0;
        double clean = keys(t, 8.4, 0, 8.6, 1, 9.7, 1, 9.9, 0) + keys(t, 10.2, 0, 10.3, 1, 10.8, 1, 11, 0);
        double[][] bend = droop(0.95);
        for (int i = 0; i < bend.length; i++) {
            bend[i][0] = (bend[i][0] + twitch * (i % 2 == 1 ? -30 : 20)) * down;
            bend[i][1] = (bend[i][1] * 0.4 + SHOCK_TIPS[i] - 25 * twitch) * down;
        }
        boolean dazed = t > 6.4 && t < 8.4;
        StarPose pose = new StarPose().at(7, 3.7, 1.3 + 0.4 * thrown).bend(bend)
                .reach(1 + 0.3 * down, 1 + 0.25 * down, 1, 1 + 0.35 * down)
                .eyes(shockEyes(t, twitch > 0, cough > 0 || clean > 0.4),
                        dazed ? Math.round(swing(t, 0.9, 1)) : t > 11 ? 1 : 0, dazed ? 1 : 0);
        pose.size = (float) (1 - 0.12 * thrown);
        pose.x = (float) (-2.2 * thrown * (1 - down * 0.4));
        pose.y = (float) (-1.6 * Math.sin(flight * Math.PI) + 1.6 * down - cough);
        pose.rot = (float) (-360 * ease(flight) * (t < 3.8 ? 1 : 0) - 14 * down + Math.sin(t * 36) * 24 * clean);
        pose.shake = (float) (0.9 * twitch + 0.12 * down + 0.3 * cough);
        pose.soot = (float) (grip ? 0 : keys(t, 3, 1, 8.5, 1, 9.6, 0.45, 10.3, 0.45, 10.9, 0));
        pose.dim = (float) (0.5 * down * (1 - twitch));
        pose.bars = (float) (!grip && t < 4.2 ? Math.sin((t - 3) * 40) * (4.2 - t) * 1.8 : 0);
        if (grip) {
            return zapped(pose, (float) t, (float) surge);
        }
        double burst = (t - 3) / 0.6;
        for (int i = 0; burst > 0 && burst < 1 && i < 18; i++) {
            double angle = i * 0.349;
            double far = 4 + 9 * burst * (0.6 + 0.4 * noise(i, 2));
            pose.bits.add(new Bit(Math.round(Math.cos(angle) * far), Math.round(Math.sin(angle) * far),
                    i % 3 == 0 ? WHITE : i % 3 == 1 ? RED : GOLD));
        }
        if (twitch > 0) {
            List<Bit> bolts = bolts(t);
            for (int i = 0; i < bolts.size(); i++) {
                if (i % 16 < 4) {
                    pose.bits.add(bolts.get(i));
                }
            }
        }
        for (int i = 0; t < 8.4 && i < SMOKE_PLACES.length; i++) {
            double k = (t * 0.55 + i * 0.167) % 1;
            pose.bits.add(new Bit(SMOKE_PLACES[i] + Math.round(swing(k + i, 0.8, 1)), -3 - 11 * k,
                    k < 0.35 ? SOOT : k < 0.7 ? SMOKE : LIGHT_SMOKE));
        }
        return pose.bits(fling(t, 8.5, 1.2)).bits(fling(t, 10.2, 0.7));
    }

    /**
     * Gives the eyes of the star after a shock.
     *
     * @param t time since the scene began in seconds
     * @param twitch whether it twitches
     * @param shut whether something closes its eyes
     * @return which halves show
     */
    private static Eyes shockEyes(double t, boolean twitch, boolean shut) {
        if (t < 3.8) {
            return Eyes.OPEN;
        }
        if (t < 6.4) {
            return twitch ? Eyes.OPEN : Eyes.SHUT;
        }
        return shut ? Eyes.SHUT : t < 8.4 ? Eyes.LOW : Eyes.OPEN;
    }

    /**
     * Lets lightning run away from the star.
     *
     * @param t time in seconds
     * @return the pixels of eight bolts
     */
    private static List<Bit> bolts(double t) {
        List<Bit> bits = new ArrayList<>();
        int n = (int) Math.floor(t * 9);
        for (int i = 0; i < 8; i++) {
            double angle = i * 0.785 + noise(n, i) * 0.6;
            for (int k = 0; k < 8; k++) {
                double far = 3.5 + k * 1.3;
                double off = (noise(n + k, i + 7) - 0.5) * 2.4;
                bits.add(new Bit(Math.round(Math.cos(angle) * far - Math.sin(angle) * off),
                        Math.round(Math.sin(angle) * far + Math.cos(angle) * off), k % 2 == 1 ? RED : PALE));
            }
        }
        return bits;
    }

    /**
     * Shakes a star that hangs on the charged grate and lets its bones shine through.
     *
     * @param pose the pose without the shock, which changes
     * @param seconds a running time
     * @param strength strength of the shock, 0 to 1
     * @return the same pose
     */
    static StarPose zapped(StarPose pose, float seconds, float strength) {
        double t = seconds;
        double k = strength;
        if (k < 0.05) {
            return pose;
        }
        for (int i = 0; i < 4; i++) {
            double jerk = (i % 2 == 1 ? 1 : -1) * swing(t + i * 0.07, 10, 22) * k;
            pose.bend[i][0] = (float) (pose.bend[i][0] * (1 - k) + jerk);
            pose.bend[i][1] = (float) (pose.bend[i][1] * (1 - k) + jerk);
            pose.reach[i] = (float) (pose.reach[i] * (1 - k) + (1.35 + swing(t + i * 0.13, 8, 0.2)) * k);
        }
        boolean bones = t * 3 % 1 < 0.5;
        pose.volt = strength;
        pose.shake = (float) Math.max(pose.shake, 1.7 * k);
        pose.size = (float) (pose.size * (1 + 0.1 * k + swing(t, 7, 0.05) * k));
        pose.rot = (float) (pose.rot * (1 - k) + swing(t, 8, 9) * k);
        pose.xray = bones ? 1 : 0;
        pose.hot = bones ? 0 : strength;
        pose.soot = 0;
        pose.dim = 0;
        pose.red = 0;
        pose.bars = (float) (pose.bars + swing(t, 12, 1.6) * k);
        pose.push = (float) (0.18 * k * (1 + swing(t, 9, 1)));
        return pose.eyes(Eyes.OPEN, 0, 0).bits(bolts(t));
    }

    /**
     * Lets the star touch the grate with care after the signal is gone, and sigh.
     *
     * @param random source of chance from 0 to 1
     * @return the scene
     */
    static StarScene safe(DoubleSupplier random) {
        return new StarScene(Mood.SAFE, 6, StarGrateScenes::testing,
                List.of(new Cue(0.6, Role.SNIFF, 0.6), new Cue(3.7, Role.MOPE, 0.5)));
    }

    /**
     * Shows the star that tests the grate.
     *
     * @param t time since the scene began in seconds
     * @return a new pose
     */
    private static StarPose testing(double t) {
        double out = keys(t, 0.4, 0, 1.5, 0.6, 1.8, 0.45, 2.5, 1, 3.6, 1, 4, 0);
        double sigh = keys(t, 3.6, 0, 4, 1, 5.4, 1, 6, 0);
        double duck = 0.35 * keys(t, 0, 1, 3, 1, 3.6, 0);
        double inner = 60 * duck;
        double outer = 80 * duck;
        StarPose pose = new StarPose().reach(1, 1 + 0.45 * out, 1, 1)
                .bend(new double[][] {{inner, outer}, {inner * (1 - out) - 20 * out, outer * (1 - out)},
                    {inner, outer}, {inner - 30 * sigh, outer}})
                .eyes(t > 2 && t < 2.9 ? Eyes.SHUT : sigh > 0.5 ? Eyes.LOW : Eyes.OPEN, t < 4 ? 1 : 0, 0);
        pose.y = (float) (1.2 * sigh);
        pose.rot = (float) (-6 * out);
        pose.shake = t < 2.6 ? 0.2F : 0;
        return pose;
    }

    /**
     * Shows the star while the forge runs: panic, pain, exhaustion and the shaking off of the soot.
     *
     * @param share point in the run, 0 to 1
     * @param seconds a running time
     * @return a new pose
     */
    static StarPose toil(float share, float seconds) {
        double r = share;
        double t = seconds;
        double fear = keys(r, 0, 0.3, 0.06, 0.35, 0.17, 1, 0.24, 1, 0.28, 0);
        double slap = keys(r, 0.2, 0, 0.235, 1, 0.28, 0.2);
        double pain = keys(r, 0.26, 0, 0.31, 1, 0.5, 1, 0.54, 0);
        double limp = keys(r, 0.52, 0, 0.6, 1, 0.84, 1, 0.88, 0);
        double jolt = keys(r, 0.88, 0, 0.9, 1, 0.965, 1, 0.98, 0);
        double pull = 1 + 0.18 * Math.sin(t * 21);
        boolean jerk = limp > 0.9 && t % 1.7 < 0.15;
        double calm = fear * (1 - pain);
        double[][] bend = droop(limp);
        double[][] tuck = ball(0.55 * fear);
        for (int i = 0; i < bend.length; i++) {
            bend[i][0] = DRAG[i][0] * pain * pull + bend[i][0] * (i == 1 && jerk ? 0.3 : 1) + tuck[i][0] * (1 - pain);
            bend[i][1] = DRAG[i][1] * pain * pull + bend[i][1] * (i == 1 && jerk ? -0.4 : 1) + tuck[i][1] * (1 - pain);
        }
        StarPose pose = new StarPose().bend(bend).reach(1 + 0.35 * pain - 0.25 * calm + 0.3 * limp,
                1 + 0.75 * pain * pull - 0.25 * calm + 0.3 * limp, 1 + 0.35 * pain - 0.25 * calm,
                1 - 0.25 * calm + 0.2 * pain + 0.3 * limp);
        pose.flee = toilPlace(r, t);
        pose.x = (float) (-1.4 * calm - 1.2 * slap + 1.6 * pain);
        pose.y = (float) (0.8 * limp - 0.6 * fear * (1 - limp));
        pose.rot = (float) (-14 * slap + swing(t, 7, 5) * pain - 8 * limp + Math.sin(t * 36) * 24 * jolt);
        pose.shake = (float) (0.55 * Math.max(r > 0.05 ? fear : 0, pain));
        pose.soot = (float) (0.75 * keys(r, 0.52, 0, 0.6, 1, 0.89, 1, 0.97, 0));
        pose.dim = (float) (0.55 * limp);
        pose.hot = (float) (pain * (0.6 + 0.4 * Math.sin(t * 17)));
        pose.eyes(toilEyes(r, t, jolt, slap, pain, limp),
                limp > 0.5 ? 0 : pain > 0.3 ? -1 : r > 0.02 ? 1 : 0,
                limp > 0.5 ? 1 : pain <= 0.3 && r > 0.02 && r < 0.2 ? -1 : 0);
        if (pain <= 0.2) {
            return pose.bits(fling(r, 0.89, 0.09));
        }
        for (int i = 0; i < 7; i++) {
            double a = (t * 1.6 + i * 0.143) % 1;
            pose.bits.add(new Bit(3 + 15 * a, Math.sin(i * 2.1 + t * 3) * (3.4 - 2 * a), HEAT[i % 3]));
        }
        return pose;
    }

    /**
     * Gives the eyes of the star while the forge runs.
     *
     * @param r point in the run, 0 to 1
     * @param t time since the scene began in seconds
     * @param jolt strength of the shaking, 0 to 1
     * @param slap strength of the fright, 0 to 1
     * @param pain strength of the pain, 0 to 1
     * @param limp strength of the exhaustion, 0 to 1
     * @return which halves show
     */
    private static Eyes toilEyes(double r, double t, double jolt, double slap, double pain, double limp) {
        if (jolt > 0.4) {
            return Eyes.SHUT;
        }
        if (slap > 0.5 || pain > 0.3) {
            return pain > 0.3 && t % 1.1 < 0.3 ? Eyes.OPEN : Eyes.SHUT;
        }
        if (limp > 0.5) {
            return r <= 0.8 && t % 2 < 1.5 ? Eyes.SHUT : Eyes.LOW;
        }
        return Eyes.OPEN;
    }

    /**
     * Gives where at the grate the star wants to be while the forge runs.
     *
     * @param r point in the run, 0 to 1
     * @param t time since the scene began in seconds
     * @return steps to the right and upwards from the middle of the cage in block pixels
     */
    private static float[] toilPlace(double r, double t) {
        if (r < 0.15) {
            double panic = keys(r, 0.01, 0, 0.03, 1, 0.13, 1, 0.15, 0.4);
            return new float[] {(float) (1.7 * Math.sin(t * 4.2) * panic), 0.3F};
        }
        if (r < 0.265) {
            return new float[] {-1.8F, 1.5F};
        }
        if (r < 0.53) {
            return new float[] {1.3F, 0.1F};
        }
        return r < 0.88 ? new float[] {0.8F, -0.5F} : new float[2];
    }
}
