package de.wirezat.realisticores.client.machine;

import de.wirezat.realisticores.machine.MachineBlockEntity;
import de.wirezat.realisticores.machine.MachineRun;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.WeakHashMap;
import net.minecraft.core.GlobalPos;

/** The captive nether stars near the player. */
final class Stars {
    private static final int FRESH_TICKS = 2;
    private static final int FORGOTTEN_TICKS = 20;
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
                .welcome(gameTime, distance, run.star(), StarMind.works(run));
        if (!enabled || !run.star()) {
            ALIVE.remove(machine);
            return;
        }
        Alive alive = ALIVE.get(machine);
        StarMind mind = alive == null || gameTime - alive.gameTime() > FORGOTTEN_TICKS
                ? new StarMind(Math::random) : alive.mind();
        mind.tick(run, share(machine, gameTime, 0), welcome);
        ALIVE.put(machine, new Alive(mind, gameTime));
        speak(machine, mind);
    }

    /**
     * Plays what the star lets one hear in this tick.
     *
     * @param machine the phlegethon forge
     * @param mind what the star does
     */
    private static void speak(MachineBlockEntity machine, StarMind mind) {
        StarScene.Mood mood = mind.scene().mood();
        for (StarScene.Cue cue : mind.cues()) {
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

    /**
     * Gives how the moving star of a forge looks.
     *
     * @param machine the phlegethon forge
     * @param partialTick part of the current tick, 0 to 1
     * @return the pose, empty if the star hangs still or there is none
     */
    static Optional<StarPose> pose(MachineBlockEntity machine, float partialTick) {
        long gameTime = machine.getLevel().getGameTime();
        return of(machine, gameTime).map(mind -> mind.pose(machine.clock().run(),
                share(machine, gameTime, partialTick), partialTick));
    }

    /**
     * Gives how much of the melting or of the cooling has passed.
     *
     * @param machine the phlegethon forge
     * @param gameTime current game time in ticks
     * @param partialTick part of the current tick, 0 to 1
     * @return share from 0 to 1, 0 without a run
     */
    private static float share(MachineBlockEntity machine, long gameTime, float partialTick) {
        int total = machine.clock().run().total();
        return total == 0 ? 0 : machine.clock().progress(gameTime, partialTick) / total;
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
