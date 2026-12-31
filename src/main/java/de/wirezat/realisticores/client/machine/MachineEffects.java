package de.wirezat.realisticores.client.machine;

import de.wirezat.realisticores.ModParticles;
import de.wirezat.realisticores.machine.MachineBlockEntity;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.machine.MeltColor;
import de.wirezat.realisticores.machine.PressPhase;
import de.wirezat.realisticores.smelter.SmelterBlockEntity;
import java.util.Map;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** Particles and sounds of the machines near the camera. */
public final class MachineEffects {
    private static final double RANGE = 24;
    private static final int TICKS = 20;
    private static final double PIXEL = 1 / 16.0;
    private static final double PIXEL_PER_SECOND = PIXEL / TICKS;
    private static final int HUM_TICKS = 80;
    private static final Map<MachineBlockEntity, Long> HUMS = new WeakHashMap<>();

    private MachineEffects() {
    }

    /**
     * Shows and plays what a machine does in this tick.
     *
     * @param machine the machine on the client
     */
    public static void tick(MachineBlockEntity machine) {
        Level level = machine.getLevel();
        machine.clock().tick(level.getGameTime());
        if (!Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .closerThan(machine.getBlockPos().getCenter(), RANGE)) {
            return;
        }
        if (!(machine instanceof SmelterBlockEntity smelter)) {
            hum(machine);
            return;
        }
        switch (smelter.station()) {
            case CRUCIBLE -> crucible(machine);
            case SHAFT_FURNACE -> shaftFurnace(machine);
            case PHLEGETHON_FORGE -> { }
        }
    }

    /**
     * Shows splashes and flames over the melt and plays the fire and the pouring.
     *
     * @param machine the crucible
     */
    private static void crucible(MachineBlockEntity machine) {
        MachineRun run = machine.clock().run();
        RandomSource random = machine.getLevel().random;
        if (machine.getBlockState().getValue(BlockStateProperties.LIT) && chance(random, 0.5F)) {
            play(machine, SoundEvents.FURNACE_FIRE_CRACKLE, 0.4F);
        }
        if (run.state() != MachineRun.State.RUNNING) {
            return;
        }
        if (machine.clock().passed(0.755F)) {
            play(machine, SoundEvents.BUCKET_EMPTY_LAVA, 0.25F);
        }
        float time = machine.clock().progress(machine.getLevel().getGameTime(), 0) / run.total();
        if (time < 0.45F || time > 0.9F) {
            return;
        }
        MeltColor color = MeltColor.of(run.tint());
        if (chance(random, 3)) {
            spark(machine, color.melt(), 1.5, 13, 4, 16, 25);
        }
        if (chance(random, 8)) {
            flame(machine, color.glow(), 1, 3);
        }
    }

    /**
     * Shows smoke, sparks and flames over the furnace and plays the fire and the tapping of the slag.
     *
     * @param machine the shaft furnace
     */
    private static void shaftFurnace(MachineBlockEntity machine) {
        MachineRun run = machine.clock().run();
        RandomSource random = machine.getLevel().random;
        if (machine.getBlockState().getValue(BlockStateProperties.LIT)) {
            if (chance(random, 0.25F)) {
                play(machine, SoundEvents.BLASTFURNACE_FIRE_CRACKLE, 0.4F);
            }
            if (chance(random, 6)) {
                add(machine, ParticleTypes.SMOKE, 2, 16, 0, 0, 0);
            }
        }
        if (run.state() != MachineRun.State.RUNNING) {
            return;
        }
        if (run.byproduct() != Items.AIR && machine.clock().passed(0.86F)) {
            play(machine, SoundEvents.LAVA_EXTINGUISH, 0.15F);
        }
        int color = MeltColor.of(run.tint()).glow();
        if (chance(random, 6)) {
            spark(machine, color, 3, 16.2, 3, 12, 22);
        }
        if (chance(random, 14)) {
            flame(machine, color, 1.8F, 3.4);
        }
    }

    /**
     * Keeps the press humming while all pistons push.
     *
     * @param machine the crystal press
     */
    private static void hum(MachineBlockEntity machine) {
        long now = machine.getLevel().getGameTime();
        if (!pushes(machine)) {
            HUMS.remove(machine);
        } else if (now - HUMS.getOrDefault(machine, now - HUM_TICKS) >= HUM_TICKS) {
            HUMS.put(machine, now);
            Minecraft.getInstance().getSoundManager().play(new Hum(machine));
        }
    }

    /**
     * Tells whether all four pistons of a press touch the block.
     *
     * @param machine the crystal press
     * @return true from the closing to the opening of the pistons
     */
    private static boolean pushes(MachineBlockEntity machine) {
        MachineRun run = machine.clock().run();
        if (machine.isRemoved() || run.state() != MachineRun.State.RUNNING) {
            return false;
        }
        float phase = PressPhase.of(machine.clock().progress(machine.getLevel().getGameTime(), 0), run.total());
        return phase >= 0.13F && phase < 0.83F;
    }

    /**
     * Decides whether something happens in this tick.
     *
     * @param random source of chance
     * @param perSecond how often it happens on average in a second, at most 20
     * @return true if it happens now
     */
    private static boolean chance(RandomSource random, float perSecond) {
        return random.nextFloat() * TICKS < perSecond;
    }

    /**
     * Plays a sound at a machine.
     *
     * @param machine the machine
     * @param sound the sound
     * @param volume its volume, 0 to 1
     */
    private static void play(MachineBlockEntity machine, SoundEvent sound, float volume) {
        BlockPos pos = machine.getBlockPos();
        machine.getLevel().playLocalSound(pos, sound, SoundSource.BLOCKS, volume, 1, false);
    }

    /**
     * Throws a spark or splash.
     *
     * @param machine the machine
     * @param color its colour as 0xRRGGBB
     * @param spread largest distance of its start from the middle in pixels
     * @param height height of its start in pixels
     * @param drift largest speed to the side in pixels per second
     * @param slowest lowest speed upwards in pixels per second
     * @param fastest highest speed upwards in pixels per second
     */
    private static void spark(MachineBlockEntity machine, int color, double spread, double height, double drift,
            double slowest, double fastest) {
        RandomSource random = machine.getLevel().random;
        add(machine, colored(ModParticles.SPARK.get(), color), spread, height,
                Mth.nextDouble(random, -drift, drift) * PIXEL_PER_SECOND,
                Mth.nextDouble(random, slowest, fastest) * PIXEL_PER_SECOND,
                Mth.nextDouble(random, -drift, drift) * PIXEL_PER_SECOND);
    }

    /**
     * Lets a small flame rise.
     *
     * @param machine the machine
     * @param color its colour as 0xRRGGBB
     * @param width mean width in pixels, it is 1.5 times as tall
     * @param spread largest distance of its start from the middle in pixels
     */
    private static void flame(MachineBlockEntity machine, int color, float width, double spread) {
        RandomSource random = machine.getLevel().random;
        add(machine, colored(ModParticles.VAPOR.get(), color), spread, 13,
                width * Mth.nextDouble(random, 0.7, 1.2) * 0.75 * PIXEL,
                Mth.nextDouble(random, 5, 8) * PIXEL_PER_SECOND, 0);
    }

    /**
     * Gives a particle its colour.
     *
     * @param type kind of particle
     * @param color colour as 0xRRGGBB
     * @return the coloured particle
     */
    private static ParticleOptions colored(ParticleType<ColorParticleOption> type, int color) {
        return ColorParticleOption.create(type, 0xFF000000 | color);
    }

    /**
     * Adds a particle at a random place over the middle of a machine.
     *
     * @param machine the machine
     * @param particle the particle
     * @param spread largest distance from the middle in pixels
     * @param height height in pixels
     * @param xSpeed speed in X, for flames half their height
     * @param ySpeed speed upwards in blocks per tick
     * @param zSpeed speed in Z
     */
    private static void add(MachineBlockEntity machine, ParticleOptions particle, double spread, double height,
            double xSpeed, double ySpeed, double zSpeed) {
        BlockPos pos = machine.getBlockPos();
        RandomSource random = machine.getLevel().random;
        machine.getLevel().addParticle(particle,
                pos.getX() + 0.5 + Mth.nextDouble(random, -spread, spread) * PIXEL, pos.getY() + height * PIXEL,
                pos.getZ() + 0.5 + Mth.nextDouble(random, -spread, spread) * PIXEL, xSpeed, ySpeed, zSpeed);
    }

    /** Hum of a press that fades out when the pistons open. */
    private static final class Hum extends AbstractTickableSoundInstance {
        private static final float VOLUME = 0.25F;
        private static final int FADE_TICKS = 6;

        private final MachineBlockEntity machine;

        /**
         * Creates the hum.
         *
         * @param machine the crystal press
         */
        private Hum(MachineBlockEntity machine) {
            super(SoundEvents.BEACON_AMBIENT, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.machine = machine;
            volume = VOLUME;
            x = machine.getBlockPos().getX() + 0.5;
            y = machine.getBlockPos().getY() + 0.5;
            z = machine.getBlockPos().getZ() + 0.5;
        }

        @Override
        public void tick() {
            if (volume < VOLUME || !pushes(machine)) {
                volume -= VOLUME / FADE_TICKS;
            }
            if (volume <= 0) {
                stop();
            }
        }
    }
}
