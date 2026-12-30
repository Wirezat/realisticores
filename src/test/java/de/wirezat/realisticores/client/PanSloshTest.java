package de.wirezat.realisticores.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.client.PanSlosh.Movement;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntFunction;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

class PanSloshTest {
    private static final double WALK = 0.216;
    private static final double TOLERANCE = 0.01;

    private record State(double x, double y, double heave) {
    }

    private static List<State> run(IntFunction<Movement> movement) {
        PanSlosh slosh = new PanSlosh();
        List<State> states = new ArrayList<>();
        for (int tick = 0; tick < 120; tick++) {
            slosh.step(movement.apply(tick));
            states.add(new State(slosh.x(), slosh.y(), slosh.heave()));
        }
        return states;
    }

    private static Movement walk(double vx, double vz, double yaw) {
        return new Movement(vx, vz, yaw, 0, false, false, 0);
    }

    private static void assertForward(List<State> states) {
        states.forEach(state -> assertEquals(0, state.x(), TOLERANCE));
        assertEquals(1.033, states.get(7).y(), TOLERANCE);
        assertEquals(0.441, states.get(40).y(), TOLERANCE);
        assertEquals(-0.599, states.get(58).y(), TOLERANCE);
        assertEquals(-0.010, states.get(119).y(), TOLERANCE);
    }

    @Test
    void waterHangsBackWhileWalkingAndSwingsForwardAfterStopping() {
        assertForward(run(tick -> walk(0, tick < 50 ? WALK : 0, 0)));
    }

    @Test
    void waterHangsRightWhileWalkingLeft() {
        List<State> states = run(tick -> walk(tick < 50 ? WALK : 0, 0, 0));
        states.forEach(state -> assertEquals(0, state.y(), TOLERANCE));
        assertEquals(1.033, states.get(7).x(), TOLERANCE);
        assertEquals(-0.599, states.get(58).x(), TOLERANCE);
    }

    @Test
    void waterStaysBehindATurnAndThenFollows() {
        double turn = Math.toRadians(11.25);
        List<State> states = run(tick -> new Movement(0, 0, turn * Math.min(8, tick + 1), tick < 8 ? turn : 0,
                false, false, 0));
        assertEquals(-0.402, states.get(4).x(), TOLERANCE);
        assertEquals(-0.547, states.get(7).x(), TOLERANCE);
        assertEquals(0.269, states.get(14).x(), TOLERANCE);
        assertEquals(0.391, states.get(18).x(), TOLERANCE);
    }

    @Test
    void waterPilesUpInTheAirAndHitsTheRimOnLanding() {
        List<State> states = run(tick -> new Movement(0, 0, 0, 0, tick < 11, tick == 0, tick == 11 ? 0.4 : 0));
        assertEquals(2.616, states.get(4).heave(), TOLERANCE);
        assertEquals(-2.862, states.get(12).heave(), TOLERANCE);
        assertEquals(2.278, states.get(18).heave(), TOLERANCE);
    }

    @Test
    void directionFollowsTheView() {
        assertForward(run(tick -> walk(tick < 50 ? -WALK : 0, 0, Math.PI / 2)));
    }

    @Test
    void emptyPanNeverSplashes() {
        PanSlosh slosh = new PanSlosh();
        slosh.step(new Movement(0.28, 0, 0, 0, false, false, 0.8));
        assertEquals(List.of(), slosh.frame(0).layers());
    }

    @Test
    void landingSplashesOverTheWater() {
        PanSlosh slosh = new PanSlosh();
        slosh.step(new Movement(0, 0, 0, 0, false, false, 0.4));
        assertEquals(List.of(PanLayer.of("pan/water/4_0_0"), PanLayer.of("pan/drops/2_1")),
                slosh.frame(800).layers());
    }

    @Test
    void walkingIsSilent() {
        PanSlosh slosh = new PanSlosh();
        for (int tick = 0; tick < 50; tick++) {
            slosh.step(walk(0, WALK, 0));
            assertEquals(0, slosh.sound(false));
        }
    }

    @Test
    void sprintingSloshesEveryTwelveTicks() {
        PanSlosh slosh = new PanSlosh();
        List<Float> sounds = new ArrayList<>();
        for (int tick = 0; tick < 36; tick++) {
            slosh.step(walk(0, 0.281, 0));
            sounds.add(slosh.sound(true));
        }
        assertEquals(List.of(0.12F, 0.12F, 0.12F), sounds.stream().filter(volume -> volume > 0).toList());
    }

    @Test
    void fastTurnIsHeard() {
        PanSlosh slosh = new PanSlosh();
        slosh.step(new Movement(0, 0, 0, Math.toRadians(-9), false, false, 0));
        assertEquals(0.15F, slosh.sound(false));
    }

    @Test
    void landingIsHeardAtOnce() {
        PanSlosh slosh = new PanSlosh();
        slosh.step(walk(0, 0.281, 0));
        assertEquals(0.12F, slosh.sound(true));
        slosh.step(new Movement(0, 0, 0, 0, false, false, 0.4));
        assertEquals(0.25F, slosh.sound(true));
    }

    @Test
    void teleportIsNoMovement() {
        Movement movement = PanSlosh.movement(Vec3.ZERO, new Vec3(100, 0, 0), 0, 0, false, new Vec3(0, -1, 0), true);
        assertEquals(0, movement.vx());
        assertEquals(0, movement.vz());
        assertEquals(0, movement.impact());
    }

    @Test
    void stairsDoNotSplash() {
        assertEquals(0, landing(-0.23).impact());
        assertEquals(0.37, landing(-0.37).impact());
    }

    @Test
    void onlyARiseOffTheGroundIsAJump() {
        Vec3 up = new Vec3(0, 0.42, 0);
        assertTrue(PanSlosh.movement(Vec3.ZERO, up, 0, 0, true, Vec3.ZERO, false).jumped());
        assertFalse(PanSlosh.movement(Vec3.ZERO, up.reverse(), 0, 0, true, Vec3.ZERO, false).jumped());
    }

    @Test
    void turnTakesTheShortWay() {
        Movement movement = PanSlosh.movement(Vec3.ZERO, Vec3.ZERO, 179, -179, false, Vec3.ZERO, false);
        assertEquals(Math.toRadians(2), movement.turn(), 1.0E-6);
    }

    private static Movement landing(double lastRise) {
        return PanSlosh.movement(Vec3.ZERO, Vec3.ZERO, 0, 0, false, new Vec3(0, lastRise, 0), true);
    }
}
