package de.wirezat.realisticores.client;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** The water of one carried pan as a single mass in a bowl, moved one step per tick. */
final class PanSlosh {
    private static final double STIFFNESS = 0.105;
    private static final double DAMPING = 0.05;
    private static final double INERTIA = 0.8;
    private static final double LAG = 0.25;
    private static final double ARM = 0.6;
    private static final double SMOOTHING = 0.35;
    private static final double AIR_WEIGHT = 0.15;
    private static final double HEAVE_STIFFNESS = 0.30;
    private static final double HEAVE_DAMPING = 0.12;
    private static final double AIR_HEAVE = 1.7;
    private static final double DIP_STIFFNESS = 0.32;
    private static final double DIP_DAMPING = 0.42;
    private static final double AIR_DIP = -2.0;
    private static final double BIG_SPLASH = 0.3;
    private static final double SWIRL_SPEED = 0.035;

    private static final int DIRECTIONS = 16;
    private static final int STRENGTHS = 4;
    private static final int PHASES = 8;
    private static final int DROPS = 7;

    private static final double FAST_TURN = Math.toRadians(8);
    private static final int TURN_SOUND_TICKS = 10;
    private static final int SPRINT_SOUND_TICKS = 12;
    private static final float LANDING_VOLUME = 0.25F;
    private static final float TURN_VOLUME = 0.15F;
    private static final float SPRINT_VOLUME = 0.12F;

    private static final double TELEPORT = 3.0;
    private static final double MIN_IMPACT = 0.25;
    private static final double MIN_JUMP = 0.2;

    private double x;
    private double y;
    private double speedX;
    private double speedY;
    private double panX;
    private double panZ;
    private double turn;
    private double waterTurn;
    private double phase;
    private double heave;
    private double heaveSpeed;
    private double dip;
    private double lastDip;
    private double dipSpeed;
    private int spray = DROPS;
    private int spraySize;
    private boolean landed;
    private boolean turnedFast;
    private int quietTicks = SPRINT_SOUND_TICKS;

    /**
     * What the carrier of a pan did in one tick.
     *
     * @param vx blocks moved along the world's x axis
     * @param vz blocks moved along the world's z axis
     * @param yaw view direction in radians, 0 toward positive z
     * @param turn change of the view direction in radians, positive to the right
     * @param airborne whether the carrier jumps or falls
     * @param jumped whether the carrier left the ground upward in this tick
     * @param impact falling speed of a landing in this tick in blocks per tick, otherwise 0
     */
    record Movement(double vx, double vz, double yaw, double turn, boolean airborne, boolean jumped, double impact) {
    }

    /**
     * Tells whether a carrier moved too far in one tick to have walked, ridden or fallen.
     *
     * @param before position one tick ago
     * @param now current position
     * @return true for a teleport
     */
    static boolean teleported(Vec3 before, Vec3 now) {
        return before.distanceToSqr(now) > TELEPORT * TELEPORT;
    }

    /**
     * Gives the movement between two ticks.
     *
     * @param before position one tick ago
     * @param now current position
     * @param yawBefore view direction one tick ago in degrees
     * @param yawNow current view direction in degrees
     * @param airborne whether the carrier jumps or falls now
     * @param lastDelta movement of the tick before
     * @param wasAirborne whether the carrier jumped or fell one tick ago
     * @return the movement, without speed and impact for a teleport
     */
    static Movement movement(Vec3 before, Vec3 now, double yawBefore, double yawNow, boolean airborne, Vec3 lastDelta,
            boolean wasAirborne) {
        double yaw = Math.toRadians(yawNow);
        double turn = Math.toRadians(Mth.wrapDegrees(yawNow - yawBefore));
        if (teleported(before, now)) {
            return new Movement(0, 0, yaw, turn, airborne, false, 0);
        }
        Vec3 delta = now.subtract(before);
        boolean jumped = airborne && !wasAirborne && delta.y > MIN_JUMP;
        boolean landed = wasAirborne && !airborne && -lastDelta.y >= MIN_IMPACT;
        return new Movement(delta.x, delta.z, yaw, turn, airborne, jumped, landed ? -lastDelta.y : 0);
    }

    /**
     * Moves the water by one tick.
     *
     * @param movement what the carrier did in this tick
     */
    void step(Movement movement) {
        double sin = Math.sin(movement.yaw());
        double cos = Math.cos(movement.yaw());
        double accelerationX = (movement.vx() - panX) * SMOOTHING;
        double accelerationZ = (movement.vz() - panZ) * SMOOTHING;
        panX += accelerationX;
        panZ += accelerationZ;
        double turned = Mth.lerp(SMOOTHING, turn, movement.turn());
        double right = -accelerationX * cos - accelerationZ * sin + ARM * (turned - turn);
        double forward = -accelerationX * sin + accelerationZ * cos - ARM * turned * turned;
        double lagRight = -panX * cos - panZ * sin + ARM * turned;
        double lagForward = -panX * sin + panZ * cos;
        turn = turned;
        rotate(-turned * 0.8);
        kick(movement);

        double weight = movement.airborne() ? AIR_WEIGHT : 1.0;
        speedX += -STIFFNESS * weight * x - DAMPING * speedX - INERTIA * right - LAG * lagRight * weight;
        speedY += -STIFFNESS * weight * y - DAMPING * speedY + INERTIA * forward + LAG * lagForward * weight;
        x += speedX;
        y += speedY;
        waterTurn += (turned - waterTurn) * 0.06;
        phase += (waterTurn - turned) * PHASES / (2 * Math.PI);
        double restingHeave = movement.airborne() ? AIR_HEAVE : 0.0;
        heaveSpeed += HEAVE_STIFFNESS * (restingHeave - heave) - HEAVE_DAMPING * heaveSpeed;
        heave += heaveSpeed;
        double restingDip = movement.airborne() ? AIR_DIP : 0.0;
        dipSpeed += DIP_STIFFNESS * (restingDip - dip) - DIP_DAMPING * dipSpeed;
        lastDip = dip;
        dip += dipSpeed;
        spray = Math.min(DROPS, spray + 1);
        landed = movement.impact() > 0;
        turnedFast = Math.abs(movement.turn()) >= FAST_TURN;
    }

    /**
     * Turns the water against the pan.
     *
     * @param angle angle in radians
     */
    private void rotate(double angle) {
        double sin = Math.sin(angle);
        double cos = Math.cos(angle);
        double oldX = x;
        double oldSpeedX = speedX;
        x = oldX * cos - y * sin;
        y = oldX * sin + y * cos;
        speedX = oldSpeedX * cos - speedY * sin;
        speedY = oldSpeedX * sin + speedY * cos;
    }

    /**
     * Pushes the water and the pan on a landing or a jump.
     *
     * @param movement what the carrier did in this tick
     */
    private void kick(Movement movement) {
        double impact = movement.impact();
        if (impact > 0) {
            speedX *= 1.6;
            speedY *= 1.6;
            heaveSpeed = -Math.min(3.2, 5.5 * impact);
            dipSpeed = Math.min(4.5, 7.0 * impact);
            spray = 0;
            spraySize = impact > BIG_SPLASH ? 2 : 1;
        } else if (movement.jumped()) {
            heaveSpeed = -0.9;
            dipSpeed = 1.6;
        }
    }

    /**
     * Gives how far the water hangs to the right.
     *
     * @return offset, about 1 while walking, negative to the left
     */
    double x() {
        return x;
    }

    /**
     * Gives how far the water hangs to the back.
     *
     * @return offset, about 1 while walking, negative to the front
     */
    double y() {
        return y;
    }

    /**
     * Gives how the water stands upright.
     *
     * @return positive piled up in the middle, negative thrown up the rim, 0 flat
     */
    double heave() {
        return heave;
    }

    /**
     * Gives how far the whole pan is pushed down.
     *
     * @param partialTick progress from the last tick to this one, 0 to 1
     * @return offset, positive downward
     */
    double dip(float partialTick) {
        return Mth.lerp(partialTick, lastDip, dip);
    }

    /**
     * Gives how loud the water sloshes in this tick. To be called once after each step.
     *
     * @param sprinting whether the carrier sprints
     * @return volume, 0 for silence
     */
    float sound(boolean sprinting) {
        quietTicks++;
        float volume = 0;
        if (landed) {
            volume = LANDING_VOLUME;
        } else if (turnedFast && quietTicks >= TURN_SOUND_TICKS) {
            volume = TURN_VOLUME;
        } else if (sprinting && quietTicks >= SPRINT_SOUND_TICKS) {
            volume = SPRINT_VOLUME;
        }
        if (volume > 0) {
            quietTicks = 0;
        }
        return volume;
    }

    /**
     * Draws the water as it stands now.
     *
     * @param water water in millibuckets
     * @return water, swirl and spray from bottom to top, nothing for an empty pan
     */
    PanFrame frame(int water) {
        int level = PanFrame.level(water);
        if (level == 0) {
            return PanFrame.still(water);
        }
        List<PanLayer> layers = new ArrayList<>();
        long strength = Math.round(STRENGTHS * Math.tanh(Math.hypot(x, y) * 1.1));
        long direction = Math.floorMod(Math.round(Math.atan2(y, x) * DIRECTIONS / (2 * Math.PI)), DIRECTIONS);
        long column = strength == 0 ? 0 : 1 + (strength - 1) * DIRECTIONS + direction;
        long row = Math.clamp(Math.round(heave), -2, 2) + 2;
        layers.add(PanLayer.of("pan/water/" + level + "_" + row + "_" + column));
        if (Math.abs(waterTurn - turn) > SWIRL_SPEED) {
            layers.add(PanLayer.of("pan/swirl/" + level + "_" + Math.floorMod(Mth.floor(phase), PHASES)));
        }
        if (spray < DROPS && level > 1) {
            layers.add(PanLayer.of("pan/drops/" + spraySize + "_" + spray));
        }
        return new PanFrame(layers);
    }
}
