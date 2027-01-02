package de.wirezat.realisticores.client.machine;

import static de.wirezat.realisticores.client.machine.StarMotion.ease;
import static de.wirezat.realisticores.client.machine.StarMotion.fling;
import static de.wirezat.realisticores.client.machine.StarMotion.keys;
import static de.wirezat.realisticores.client.machine.StarMotion.noise;
import static de.wirezat.realisticores.client.machine.StarMotion.rand;

import de.wirezat.realisticores.client.machine.StarScene.Cue;
import de.wirezat.realisticores.client.machine.StarScene.Mood;
import de.wirezat.realisticores.machine.MachineRun;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.DoubleSupplier;
import net.minecraft.util.Mth;

/** Decides what the captive nether star of one forge does and remembers where it is. */
final class StarMind {
    private static final float TICKS = 20;
    private static final int CLOCK = 24_000;
    private static final float SHORTEST_WAIT = 20;
    private static final float LONGEST_WAIT = 120;
    private static final float LARGEST_CHANCE = 0.0043F;
    private static final float CLEAN = 0.05F;
    private static final float SHOCK_FROM = 0.165F;
    private static final float SHOCK_TO = 0.26F;
    private static final float SPENT = 0.7F;
    private static final float REVIVES = 0.85F;
    private static final float REST = 0.75F;
    private static final float SHAKEN = 0.97F;
    private static final List<Cue> WIRED_TOIL_CUES =
            StarGrateScenes.join(StarGrateScenes.TOIL_CUES, StarGrateScenes.TOIL_SHOCK_CUES);
    private static final Set<Mood> WIRED = Set.of(Mood.SHOCK, Mood.SAFE, Mood.FLEE);
    private static final List<Mood> AT_THE_GRATE = List.of(Mood.SAD, Mood.RAGE, Mood.DISGUST, Mood.TIRED);
    private static final List<Mood> ANYWHERE = List.of(Mood.SAD, Mood.RAGE, Mood.DISGUST, Mood.TIRED, Mood.DIVE,
            Mood.SWIM, Mood.BATH);
    private static final StarScene TOIL = new StarScene(Mood.TOIL, Float.POSITIVE_INFINITY,
            seconds -> StarGrateScenes.toil(0, seconds), List.of());

    private final DoubleSupplier random;
    private StarScene scene;
    private int clock;
    private int elapsed;
    private float heard;
    private List<Cue> cues = List.of();
    private float[] den = new float[2];
    private float[] denBefore = den;
    private boolean moved;
    private float waited;
    private boolean ripe;
    private Mood before;
    private boolean powered;
    private boolean hurt;
    private boolean awaitsSafety;
    private boolean awaitsJoy;
    private final Map<StarVoice.Role, Integer> spoken = new EnumMap<>(StarVoice.Role.class);
    private float washed;
    private float soot;
    private float suffered;
    private boolean spent;

    /**
     * Creates a star that stands at the grate.
     *
     * @param random source of chance from 0 to 1
     */
    StarMind(DoubleSupplier random) {
        this.random = random;
        begin(StarGrateScenes.stand(random));
    }

    /**
     * Gives how likely a scene begins.
     *
     * @param waited time the star has stood and walked since the last scene in seconds
     * @return chance in each tick, 0 to 1
     */
    static float chance(float waited) {
        float share = Mth.clamp((waited - SHORTEST_WAIT) / (LONGEST_WAIT - SHORTEST_WAIT), 0, 1);
        return share < 1 ? share * LARGEST_CHANCE : 1;
    }

    /**
     * Starts a scene.
     *
     * @param scene the scene
     */
    void begin(StarScene scene) {
        this.scene = scene;
        elapsed = 0;
        heard = -1;
        moved = false;
        spoken.clear();
    }

    /**
     * Gives what the star does.
     *
     * @return the running scene
     */
    StarScene scene() {
        return scene;
    }

    /**
     * Gives what the scene lets one hear.
     *
     * @return the sounds of the last tick
     */
    List<Cue> cues() {
        return cues;
    }

    /**
     * Leaves out sounds that follow too soon on the same one in this scene.
     *
     * @param due the sounds of this tick
     * @return the sounds to play
     */
    List<Cue> spaced(List<Cue> due) {
        List<Cue> kept = new ArrayList<>();
        for (Cue cue : due) {
            Integer last = spoken.get(cue.role());
            if (last == null || elapsed - last >= cue.role().gap()) {
                spoken.put(cue.role(), elapsed);
                kept.add(cue);
            }
        }
        return kept;
    }

    /**
     * Moves on by one tick.
     *
     * @param run what the forge does
     * @param share point in the run, 0 to 1
     * @param welcome whether the player has just come back
     */
    void tick(MachineRun run, float share, boolean welcome) {
        clock = (clock + 1) % CLOCK;
        elapsed++;
        denBefore = den;
        boolean running = works(run);
        awaitsJoy = !running && (awaitsJoy || welcome);
        if (run.powered() != powered) {
            powered = run.powered();
            awaitsSafety = !powered && hurt;
        }
        if (running) {
            work(run, share);
        } else {
            spent = false;
            suffered = 0;
            rest(run.state() == MachineRun.State.PAUSED);
        }
        if (scene == TOIL) {
            suffer(run, share);
            return;
        }
        settle();
        float now = elapsed / TICKS;
        float from = heard;
        cues = scene.cues().stream().filter(cue -> cue.at() > from && cue.at() <= now).toList();
        heard = now;
    }

    /**
     * Tells whether the star has to suffer.
     *
     * @param run what the forge does
     * @return true while it melts and until its products are cold
     */
    static boolean works(MachineRun run) {
        return run.state() == MachineRun.State.RUNNING || run.state() == MachineRun.State.COOLING;
    }

    /**
     * Gives how far the suffering has come. Melting ends in exhaustion, which lasts until the star can recover while
     * the products cool.
     *
     * @param run what the forge does
     * @param share point in the melting or cooling, 0 to 1
     * @return point in the movement of the star, 0 to 1
     */
    private float suffering(MachineRun run, float share) {
        if (run.state() == MachineRun.State.COOLING) {
            return share < REST ? Mth.lerp(share / REST, SPENT, REVIVES)
                    : Mth.lerp((share - REST) / (1 - REST), REVIVES, 1);
        }
        return spent ? SPENT : Math.min(share, SPENT);
    }

    /**
     * Remembers whether the star is exhausted and finds what it lets one hear.
     *
     * @param run what the forge does
     * @param share point in the melting or cooling, 0 to 1
     */
    private void suffer(MachineRun run, float share) {
        float from = suffered;
        float to = suffering(run, share);
        suffered = to;
        spent = to >= SPENT && to < SHAKEN;
        cues = spaced((run.powered() ? WIRED_TOIL_CUES : StarGrateScenes.TOIL_CUES).stream()
                .filter(cue -> cue.at() > from && cue.at() <= to).toList());
    }

    /**
     * Brings the star to the grate and lets it suffer there.
     *
     * @param run what the forge does
     * @param share point in the run, 0 to 1
     */
    private void work(MachineRun run, float share) {
        if (scene.mood() == Mood.FLEE) {
            if (over()) {
                begin(TOIL);
                washed = 1;
            }
        } else if (scene != TOIL) {
            StarPose seen = scene.at(elapsed / TICKS);
            if (seen.win != null || seen.hidden || seen.deep > 0.05F) {
                float left = ((ThrownItems.landing(0) - share) * run.total() - 1) / TICKS;
                begin(StarRiverScenes.flee(seen, Math.min(StarRiverScenes.leap(seen), Math.max(left, 1 / TICKS))));
            } else {
                begin(TOIL);
                washed = seen.soot > CLEAN ? seen.soot : 0;
            }
        }
        if (scene == TOIL) {
            StarPose pose = toil(suffering(run, share), 0);
            soot = pose.soot;
            den = new float[] {Mth.lerp(0.35F, den[0], pose.flee[0]), Mth.lerp(0.35F, den[1], pose.flee[1])};
        }
    }

    /**
     * Chooses the scene while the forge does not run.
     *
     * @param paused whether the forge waits for fuel in the middle of a run
     */
    private void rest(boolean paused) {
        boolean idles = scene.mood() == Mood.STAND || scene.mood() == Mood.WALK;
        if (idles && !ripe) {
            waited += 1 / TICKS;
            ripe = random.getAsDouble() < chance(waited);
            if (ripe && scene.mood() == Mood.STAND) {
                scene = scene.until(Math.min(scene.time(), elapsed / TICKS + 0.4F));
            }
        }
        StarPose pose = scene.at(elapsed / TICKS);
        boolean free = pose.win == null && !pose.hidden && pose.deep <= 0 && pose.soot <= CLEAN;
        if (scene == TOIL) {
            begin(soot > CLEAN ? StarRiverScenes.clean(random) : StarGrateScenes.stand(random));
        } else if (scene.mood() == Mood.FLEE) {
            if (over()) {
                begin(StarRiverScenes.clean(random));
            }
        } else if (awaitsSafety && (over() || free && scene.mood() != Mood.SHOCK)) {
            awaitsSafety = false;
            hurt = false;
            begin(StarGrateScenes.safe(random));
        } else if (awaitsJoy && idles) {
            awaitsJoy = false;
            ripe = false;
            waited = 0;
            begin(StarGrateScenes.joy(random));
        } else if (over()) {
            begin(next(paused));
        }
        if (powered && !WIRED.contains(scene.mood())) {
            touch(scene.at(elapsed / TICKS));
        }
    }

    /**
     * Gives the star a shock if it touches the grate.
     *
     * @param pose how it looks now
     */
    private void touch(StarPose pose) {
        if (!pose.touch) {
            return;
        }
        den = place(pose, den);
        denBefore = den;
        hurt = true;
        begin(StarGrateScenes.shock(random));
    }

    /**
     * Picks what comes after the running scene.
     *
     * @param paused whether the forge waits for fuel in the middle of a run
     * @return the next scene
     */
    private StarScene next(boolean paused) {
        if (!ripe) {
            return scene.mood() == Mood.STAND && random.getAsDouble() < 0.4 ? StarGrateScenes.walk(random, den)
                    : StarGrateScenes.stand(random);
        }
        ripe = false;
        waited = 0;
        List<Mood> left = (paused ? AT_THE_GRATE : ANYWHERE).stream().filter(mood -> mood != before).toList();
        before = left.get((int) rand(random, 0, left.size()));
        return switch (before) {
            case SAD -> StarGrateScenes.sad(random);
            case RAGE -> StarGrateScenes.rage(random);
            case DISGUST -> StarGrateScenes.disgust(random);
            case TIRED -> StarGrateScenes.tired(random);
            case DIVE -> StarRiverScenes.dive(random);
            case SWIM -> StarRiverScenes.swim(random);
            default -> StarRiverScenes.bath(random);
        };
    }

    /** Remembers where a walk has led and picks a new place while the star is under. */
    private void settle() {
        StarPose pose = scene.at(elapsed / TICKS);
        if (pose.roam != null) {
            den = pose.roam;
        }
        if (pose.hidden && !moved) {
            double[] place = StarGrateScenes.anywhere(random);
            den = new float[] {(float) place[0], (float) place[1]};
            moved = true;
        }
    }

    /**
     * Tells whether the scene has ended.
     *
     * @return true after its last moment
     */
    private boolean over() {
        return elapsed / TICKS > scene.time();
    }

    /**
     * Gives how the star looks.
     *
     * @param run what the forge does
     * @param share point in the run, 0 to 1
     * @param partialTick part of the current tick, 0 to 1
     * @return a new pose at its place, without the light of the fire
     */
    StarPose pose(MachineRun run, float share, float partialTick) {
        StarPose pose;
        if (scene == TOIL) {
            float point = suffering(run, share);
            pose = toil(point, partialTick);
            if (run.powered() && point > SHOCK_FROM && point < SHOCK_TO) {
                StarGrateScenes.zapped(pose, seconds(partialTick), 1);
            }
        } else {
            float t = (elapsed + partialTick) / TICKS;
            pose = scene.at(t);
            if (scene.mood() != Mood.SHOCK) {
                fade(pose, (float) ease(Mth.clamp(Math.min(t / 0.3, (scene.time() - t) / 0.4), 0, 1)));
            }
        }
        if (pose.win == null) {
            float[] place = place(pose, new float[] {Mth.lerp(partialTick, denBefore[0], den[0]),
                Mth.lerp(partialTick, denBefore[1], den[1])});
            pose.at(pose.at[0] + place[0], pose.at[1] + place[1], pose.at[2]);
            pose.slot[0] = (place[0] - 1) * 1.05F;
            pose.slot[1] = -(place[1] - 0.7F) * 1.4F;
        }
        double frame = Math.floor(seconds(partialTick) * 30);
        pose.jx = (float) ((noise(frame, 1) * 2 - 1) * pose.shake);
        pose.jy = (float) ((noise(frame, 2) * 2 - 1) * pose.shake);
        return pose;
    }

    /**
     * Shows the star while the forge runs, at first still shaking off its soot.
     *
     * @param share point in the movement, 0 to 1
     * @param partialTick part of the current tick, 0 to 1
     * @return a new pose
     */
    private StarPose toil(float share, float partialTick) {
        float seconds = seconds(partialTick);
        StarPose pose = StarGrateScenes.toil(share, seconds);
        double wash = (elapsed + partialTick) / TICKS;
        if (washed > 0 && wash < 1) {
            pose.soot = Math.max(pose.soot, (float) keys(wash, 0.1, washed, 0.9, 0));
            pose.rot += (float) (Math.sin(seconds * 36) * 24 * keys(wash, 0, 0, 0.15, 1, 0.7, 1, 0.9, 0));
            pose.bits(fling(wash, 0.1, 0.8));
        }
        return pose;
    }

    /**
     * Gives a running time.
     *
     * @param partialTick part of the current tick, 0 to 1
     * @return seconds, starting again every 20 minutes
     */
    private float seconds(float partialTick) {
        return (clock + partialTick) / TICKS;
    }

    /**
     * Weakens the movement of a pose.
     *
     * @param pose the pose, which changes
     * @param strength what is left of the movement, 0 to 1
     */
    private static void fade(StarPose pose, float strength) {
        pose.x *= strength;
        pose.y *= strength;
        pose.rot *= strength;
        pose.dim *= strength;
        pose.red *= strength;
        pose.hot *= strength;
        for (int spike = 0; spike < 4; spike++) {
            pose.bend[spike][0] *= strength;
            pose.bend[spike][1] *= strength;
            pose.reach[spike] = 1 + (pose.reach[spike] - 1) * strength;
        }
    }

    /**
     * Gives where at the grate a pose is, kept inside the cage.
     *
     * @param pose the pose
     * @param den place of the star without a walk
     * @return steps to the right and upwards from the middle of the cage in block pixels
     */
    private static float[] place(StarPose pose, float[] den) {
        float[] from = pose.roam != null ? pose.roam : den;
        return new float[] {Mth.clamp(from[0] + pose.drift[0], -1.9F, 4), Mth.clamp(from[1] + pose.drift[1], -0.6F, 2)};
    }
}
