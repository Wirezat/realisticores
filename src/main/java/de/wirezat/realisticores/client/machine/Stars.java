package de.wirezat.realisticores.client.machine;

import de.wirezat.realisticores.machine.MachineBlockEntity;
import de.wirezat.realisticores.machine.MachineRun;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.GlobalPos;

/** The captive nether stars near the player. */
final class Stars {
    private static final int FRESH_TICKS = 2;
    private static final int FORGOTTEN_TICKS = 20;
    private static final List<StarScene.Cue> WIRED_TOIL_CUES =
            StarGrateScenes.join(StarGrateScenes.TOIL_CUES, StarGrateScenes.TOIL_SHOCK_CUES);
    private static final Map<MachineBlockEntity, Alive> ALIVE = new WeakHashMap<>();
    private static final Map<GlobalPos, Visit> VISITS = new HashMap<>();

    private Stars() {
    }

    /**
     * A moving star.
     *
     * @param mind what it does
     * @param gameTime game time of its last tick
     */
    private record Alive(StarMind mind, long gameTime) {
    }

    /**
     * Moves the star of a forge near the player by one tick.
     *
     * @param machine the phlegethon forge
     * @param place where it stands
     * @param gameTime current game time in ticks
     * @param distance distance to the player in blocks
     * @param enabled whether the player wants stars to move
     */
    static void tick(MachineBlockEntity machine, GlobalPos place, long gameTime, double distance, boolean enabled) {
        MachineRun run = machine.clock().run();
        boolean welcome = VISITS.computeIfAbsent(place, key -> new Visit())
                .welcome(gameTime, distance, run.star(), run.state() == MachineRun.State.RUNNING);
        if (!enabled || !run.star()) {
            ALIVE.remove(machine);
            return;
        }
        Alive alive = ALIVE.get(machine);
        StarMind mind = alive == null || gameTime - alive.gameTime() > FORGOTTEN_TICKS
                ? new StarMind(Math::random) : alive.mind();
        mind.tick(run, run.total() == 0 ? 0 : machine.clock().progress(gameTime, 0) / run.total(), welcome);
        ALIVE.put(machine, new Alive(mind, gameTime));
        speak(machine, mind, run.powered());
    }

    /**
     * Plays what the star lets one hear in this tick.
     *
     * @param machine the phlegethon forge
     * @param mind what the star does
     * @param powered whether the grate is charged
     */
    private static void speak(MachineBlockEntity machine, StarMind mind, boolean powered) {
        StarScene.Mood mood = mind.scene().mood();
        List<StarScene.Cue> cues = mind.cues();
        if (mood == StarScene.Mood.TOIL) {
            cues = mind.spaced((powered ? WIRED_TOIL_CUES : StarGrateScenes.TOIL_CUES).stream()
                    .filter(cue -> machine.clock().passed(cue.at())).toList());
        }
        for (StarScene.Cue cue : cues) {
            StarVoice.play(machine, cue, () -> mind.scene().mood() == mood
                    && of(machine, machine.getLevel().getGameTime()).isPresent());
        }
    }

    /**
     * Finds the moving star of a forge.
     *
     * @param machine the phlegethon forge
     * @param gameTime current game time in ticks
     * @return the star, empty if it hangs still or there is none
     */
    static Optional<StarMind> of(MachineBlockEntity machine, long gameTime) {
        return Optional.ofNullable(ALIVE.get(machine))
                .filter(alive -> !machine.isRemoved() && gameTime - alive.gameTime() <= FRESH_TICKS)
                .map(Alive::mind);
    }

    /** Forgets all stars and visits. */
    static void forget() {
        ALIVE.clear();
        VISITS.clear();
    }

    /** Notices when the player comes back to a forge after a long time. */
    static final class Visit {
        private static final int ABSENCE = 6000;
        private static final double CLOSE = 5;
        private static final int LOADING = 100;

        private long last = -ABSENCE;
        private long since;
        private boolean open;
        private boolean starBefore;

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
            if (gameTime - last >= ABSENCE) {
                open = true;
                since = gameTime;
            }
            last = gameTime;
            if (star && !starBefore && gameTime - since > LOADING) {
                open = false;
            }
            starBefore = star;
            if (!open || distance > CLOSE) {
                return false;
            }
            open = false;
            return star && !running;
        }
    }
}
