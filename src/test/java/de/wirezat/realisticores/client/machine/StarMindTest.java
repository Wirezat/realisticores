package de.wirezat.realisticores.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.client.machine.StarScene.Mood;
import de.wirezat.realisticores.client.machine.Stars.Visit;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.machine.MachineRun.State;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.DoubleSupplier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class StarMindTest {
    private static final DoubleSupplier HALF = () -> 0.5;

    private static MachineRun run(State state, int total, boolean powered) {
        return new MachineRun(state, 0, total, Items.AIR, Items.AIR, Items.AIR, 0).withStar(true)
                .withPowered(powered);
    }

    private static List<Mood> moods(StarMind mind, MachineRun run, int ticks) {
        List<Mood> moods = new ArrayList<>();
        StarScene last = null;
        for (int tick = 0; tick < ticks; tick++) {
            mind.tick(run, 0, false);
            Mood mood = mind.scene().mood();
            if (mind.scene() != last && mood != Mood.STAND && mood != Mood.WALK) {
                moods.add(mood);
            }
            last = mind.scene();
        }
        return moods;
    }

    private static Mood next(StarScene scene, boolean powered) {
        StarMind mind = new StarMind(new Random(3)::nextDouble);
        mind.begin(scene);
        while (mind.scene() == scene) {
            mind.tick(run(State.IDLE, 0, powered), 0, false);
        }
        return mind.scene().mood();
    }

    @Test
    void theChanceForASceneGrowsFromTwentySecondsToTwoMinutes() {
        assertEquals(0, StarMind.chance(20));
        assertEquals(0.00215F, StarMind.chance(70), 0.0001F);
        assertEquals(1, StarMind.chance(120));
    }

    @Test
    void noSceneComesTwiceInARowAndJoyNeverByChance() {
        List<Mood> moods = moods(new StarMind(new Random(1)::nextDouble), run(State.IDLE, 0, false), 400_000);
        assertTrue(moods.size() > 100);
        assertFalse(moods.contains(Mood.JOY));
        for (int i = 1; i < moods.size(); i++) {
            assertNotEquals(moods.get(i - 1), moods.get(i));
        }
    }

    @Test
    void onlyATouchOfTheChargedGrateShocks() {
        assertEquals(Mood.SHOCK, next(StarGrateScenes.rage(HALF), true));
        assertNotEquals(Mood.SHOCK, next(StarGrateScenes.rage(HALF), false));
        assertNotEquals(Mood.SHOCK, next(StarGrateScenes.sad(HALF), true));
    }

    @ParameterizedTest
    @ValueSource(ints = {40, 200, 1200})
    void leavesThePanBeforeTheFirstItemLands(int total) {
        StarMind mind = new StarMind(HALF);
        mind.begin(StarRiverScenes.bath(HALF));
        for (int tick = 0; tick < 300; tick++) {
            mind.tick(run(State.IDLE, 0, false), 0, false);
        }
        assertTrue(mind.pose(run(State.IDLE, 0, false), 0, 0).at[1] > 9);
        int landing = Mth.ceil(ThrownItems.landing(0) * total);
        for (int tick = 0; tick <= landing; tick++) {
            mind.tick(run(State.RUNNING, total, false), (float) tick / total, false);
        }
        StarPose pose = mind.pose(run(State.RUNNING, total, false), ThrownItems.landing(0), 0);
        assertTrue(pose.hidden || pose.at[1] <= 6.1F);
    }

    @Test
    void withoutFuelHeCleansHimselfAndStaysAtTheGrate() {
        StarMind mind = new StarMind(new Random(2)::nextDouble);
        for (int tick = 0; tick <= 140; tick++) {
            mind.tick(run(State.RUNNING, 200, false), tick / 200F, false);
        }
        MachineRun paused = run(State.PAUSED, 200, false);
        mind.tick(paused, 0.7F, false);
        assertTrue(mind.pose(paused, 0.7F, 0).soot > 0.5F);
        List<Mood> moods = moods(mind, paused, 200_000);
        assertEquals(Mood.CLEAN, moods.getFirst());
        assertTrue(Collections.disjoint(moods, Set.of(Mood.DIVE, Mood.SWIM, Mood.BATH)));
    }

    private static float soot(StarMind mind, MachineRun run, int from, int to, int total) {
        for (int tick = from; tick <= to; tick++) {
            mind.tick(run, (float) tick / total, false);
        }
        return mind.pose(run, (float) to / total, 0).soot;
    }

    @Test
    void withoutAPauseHeStaysExhaustedUntilTheProductsCool() {
        StarMind mind = new StarMind(HALF);
        MachineRun melting = run(State.RUNNING, 80, false);
        assertEquals(0, soot(mind, melting, 1, 20, 80));
        assertTrue(soot(mind, melting, 21, 80, 80) > 0.7F);
        assertTrue(soot(mind, melting, 1, 20, 80) > 0.7F);
        soot(mind, melting, 21, 80, 80);
        MachineRun cooling = run(State.COOLING, 120, false);
        assertTrue(soot(mind, cooling, 0, 90, 120) > 0.7F);
        assertEquals(0, soot(mind, cooling, 91, 119, 120), 0.01F);
        assertEquals(0, soot(mind, melting, 1, 20, 80));
    }

    @Test
    void rejoicesWhenThePlayerComesBack() {
        StarMind mind = new StarMind(HALF);
        mind.tick(run(State.IDLE, 0, false), 0, true);
        assertEquals(Mood.JOY, mind.scene().mood());
    }

    @Test
    void onlyALongAbsenceMakesAWelcome() {
        Visit visit = new Visit();
        assertFalse(visit.welcome(0, 3, false, false));
        assertFalse(visit.welcome(1, 3, true, false));
        assertFalse(visit.welcome(6_000, 3, true, false));
        assertTrue(visit.welcome(12_001, 3, true, false));
    }

    @Test
    void sootIsShakenOffWhenTheForgeStarts() {
        StarMind mind = new StarMind(HALF);
        mind.begin(StarGrateScenes.shock(HALF));
        for (int tick = 0; tick < 100; tick++) {
            mind.tick(run(State.IDLE, 0, false), 0, false);
        }
        MachineRun running = run(State.RUNNING, 200, false);
        mind.tick(running, 0, false);
        assertTrue(mind.pose(running, 0, 0).soot > 0.5F);
        for (int tick = 1; tick <= 20; tick++) {
            mind.tick(running, tick / 200F, false);
        }
        assertEquals(0, mind.pose(running, 0.1F, 0).soot, 0.01F);
    }

    @Test
    void shakesOffSootBeforeHeTestsTheGrate() {
        StarMind mind = new StarMind(HALF);
        mind.begin(StarGrateScenes.rage(HALF));
        MachineRun powered = run(State.IDLE, 0, true);
        while (mind.scene().mood() != Mood.SHOCK) {
            mind.tick(powered, 0, false);
        }
        mind.begin(StarGrateScenes.disgust(HALF));
        for (int tick = 0; tick < 30; tick++) {
            mind.tick(powered, 0, false);
        }
        MachineRun idle = run(State.IDLE, 0, false);
        float soot = 1;
        while (mind.scene().mood() == Mood.DISGUST) {
            soot = mind.pose(idle, 0, 0).soot;
            mind.tick(idle, 0, false);
        }
        assertEquals(Mood.SAFE, mind.scene().mood());
        assertEquals(0, soot, 0.1F);
    }

    @Test
    void soundsOfAShortRunDoNotPileUp() {
        assertEquals(1, screams(40));
        assertEquals(4, screams(200));
    }

    private static int screams(int total) {
        StarMind mind = new StarMind(HALF);
        int screams = 0;
        for (int tick = 0; tick < total; tick++) {
            mind.tick(run(State.RUNNING, total, false), (float) tick / total, false);
            screams += (int) mind.cues().stream()
                    .filter(cue -> cue.role() == StarVoice.Role.SCREAM).count();
        }
        return screams;
    }

    @Test
    void aStarThatWasJustPutInDoesNotCheer() {
        Visit visit = new Visit();
        assertFalse(visit.welcome(0, 10, false, false));
        assertFalse(visit.welcome(200, 6, false, false));
        assertFalse(visit.welcome(201, 6, true, false));
        assertFalse(visit.welcome(202, 4, true, false));
    }

    @Test
    void aStarThatLoadsLateStillCheers() {
        Visit visit = new Visit();
        assertFalse(visit.welcome(0, 10, false, false));
        assertFalse(visit.welcome(3, 10, true, false));
        assertTrue(visit.welcome(50, 4, true, false));
    }
}
