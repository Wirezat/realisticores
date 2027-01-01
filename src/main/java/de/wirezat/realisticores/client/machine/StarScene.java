package de.wirezat.realisticores.client.machine;

import java.util.List;
import java.util.function.Function;

/**
 * Something the captive nether star does for a while.
 *
 * @param mood kind of scene
 * @param time how long it lasts in seconds
 * @param pose gives how the star looks so many seconds after the start
 * @param cues what is heard
 */
record StarScene(Mood mood, float time, Function<Float, StarPose> pose, List<Cue> cues) {
    /** Kinds of scenes. */
    enum Mood {
        STAND, WALK, SAD, RAGE, DISGUST, TIRED, JOY, DIVE, SWIM, BATH, CLEAN, FLEE, SHOCK, SAFE, TOIL
    }

    /**
     * A sound at one moment.
     *
     * @param at seconds since the scene began, for the forge at work the share of the run
     * @param role what the sound expresses
     * @param share share of its loudest volume, 0 to 1
     */
    record Cue(float at, StarVoice.Role role, float share) {
        /**
         * Creates a sound from exact numbers.
         *
         * @param at seconds since the scene began, for the forge at work the share of the run
         * @param role what the sound expresses
         * @param share share of its loudest volume, 0 to 1
         */
        Cue(double at, StarVoice.Role role, double share) {
            this((float) at, role, (float) share);
        }
    }

    /**
     * Gives how the star looks.
     *
     * @param seconds time since the scene began
     * @return a new pose
     */
    StarPose at(float seconds) {
        return pose.apply(seconds);
    }

    /**
     * Changes when the scene ends.
     *
     * @param time how long it lasts in seconds
     * @return the changed scene
     */
    StarScene until(float time) {
        return new StarScene(mood, time, pose, cues);
    }
}
