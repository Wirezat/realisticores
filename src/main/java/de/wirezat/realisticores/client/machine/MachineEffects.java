package de.wirezat.realisticores.client.machine;

import de.wirezat.realisticores.ClientConfig;
import de.wirezat.realisticores.ModParticles;
import de.wirezat.realisticores.machine.MachineBlockEntity;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.machine.MeltColor;
import de.wirezat.realisticores.machine.PressPhase;
import de.wirezat.realisticores.smelter.SmelterBlockEntity;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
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
    private static final int RIVER_TICKS = 160;
    private static final int FIRE = 0xFFAE2C;
    private static final int STAR_FIRE = 0x86C8FA;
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
            repeat(machine, SoundEvents.BEACON_AMBIENT, 0.25F, HUM_TICKS, () -> pushes(machine));
            return;
        }
        switch (smelter.station()) {
            case CRUCIBLE -> crucible(machine);
            case SHAFT_FURNACE -> shaftFurnace(machine);
            case PHLEGETHON_FORGE -> forge(machine);
        }
    }

    /** Forgets what it knows about the machines of a world. */
    public static void forget() {
        Stars.forget();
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
     * Moves the star and shows sparks and drops over the river of fire.
     *
     * @param machine the phlegethon forge
     */
    private static void forge(MachineBlockEntity machine) {
        MachineRun run = machine.clock().run();
        RandomSource random = machine.getLevel().random;
        boolean running = run.state() == MachineRun.State.RUNNING;
        Level level = machine.getLevel();
        double distance = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition()
                .distanceTo(machine.getBlockPos().getCenter());
        Stars.tick(machine, GlobalPos.of(level.dimension(), machine.getBlockPos()), level.getGameTime(), distance,
                ClientConfig.STAR_ANIMATION.get());
        if (machine.getBlockState().getValue(BlockStateProperties.LIT)) {
            float time = running ? machine.clock().progress(machine.getLevel().getGameTime(), 0) / run.total() : 0;
            boolean boils = time > 0.19F && time < 0.6F;
            int color = run.star() ? STAR_FIRE : FIRE;
            if (chance(random, 5)) {
                spark(machine, color, 5, 6.4, 1, 6, 12);
            }
            if (chance(random, boils ? 20 : 3)) {
                spark(machine, color, 5, 6.2, 0, 8, boils ? 18 : 12);
            }
        }
        repeat(machine, SoundEvents.LAVA_AMBIENT, 0.25F, RIVER_TICKS, () -> burns(machine, false));
        if (running) {
            forgeSounds(machine, run, random);
        }
    }

    /**
     * Plays the ores, the chain, the pouring and the fire of a running forge.
     *
     * @param machine the phlegethon forge
     * @param run what it does
     * @param random source of chance
     */
    private static void forgeSounds(MachineBlockEntity machine, MachineRun run, RandomSource random) {
        for (int ore = 0; ore < 4; ore++) {
            if (machine.clock().passed(ThrownItems.landing(ore))) {
                play(machine, SoundEvents.LANTERN_PLACE, 0.15F);
            }
        }
        if (machine.clock().passed(0.17F) || machine.clock().passed(0.5F)) {
            play(machine, SoundEvents.CHAIN_STEP, 0.3F);
        }
        if (machine.clock().passed(0.21F)) {
            play(machine, run.star() ? SoundEvents.RESPAWN_ANCHOR_CHARGE : SoundEvents.BUCKET_FILL_LAVA, 0.2F);
        }
        if (machine.clock().passed(0.705F)) {
            play(machine, SoundEvents.BUCKET_EMPTY_LAVA, 0.3F);
        }
        if (run.byproduct() != Items.AIR && machine.clock().passed(0.87F)) {
            play(machine, SoundEvents.LAVA_EXTINGUISH, 0.15F);
        }
        if (!run.star()) {
            if (chance(random, 1 / 2.5F)) {
                play(machine, SoundEvents.CAMPFIRE_CRACKLE, 0.5F);
            }
            return;
        }
        if (chance(random, 1 / 2F)) {
            fading(machine, SoundEvents.FIRE_AMBIENT, 0.25F, () -> burns(machine, true));
        }
        if (chance(random, 1 / 5.5F)) {
            fading(machine, SoundEvents.RESPAWN_ANCHOR_AMBIENT, 0.3F, () -> burns(machine, true));
        }
    }

    /**
     * Tells whether a forge runs with or without a star.
     *
     * @param machine the phlegethon forge
     * @param star whether there has to be a nether star
     * @return true while it runs that way
     */
    private static boolean burns(MachineBlockEntity machine, boolean star) {
        MachineRun run = machine.clock().run();
        return !machine.isRemoved() && run.state() == MachineRun.State.RUNNING && run.star() == star;
    }

    /**
     * Plays a long sound again and again as long as a condition lasts.
     *
     * @param machine the machine
     * @param sound the sound
     * @param volume its volume, 0 to 1
     * @param ticks time from one start to the next
     * @param lasts tells whether it goes on
     */
    private static void repeat(MachineBlockEntity machine, SoundEvent sound, float volume, int ticks,
            BooleanSupplier lasts) {
        long now = machine.getLevel().getGameTime();
        if (!lasts.getAsBoolean()) {
            HUMS.remove(machine);
        } else if (now - HUMS.getOrDefault(machine, now - ticks) >= ticks) {
            HUMS.put(machine, now);
            fading(machine, sound, volume, lasts);
        }
    }

    /**
     * Plays a long sound that fades out when a condition ends.
     *
     * @param machine the machine
     * @param sound the sound
     * @param volume its volume, 0 to 1
     * @param lasts tells whether it goes on
     */
    private static void fading(MachineBlockEntity machine, SoundEvent sound, float volume, BooleanSupplier lasts) {
        Minecraft.getInstance().getSoundManager().play(new Hum(machine, sound, volume, lasts));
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

    /** Long sound of a machine that fades out when its reason ends. */
    private static final class Hum extends AbstractTickableSoundInstance {
        private static final int FADE_TICKS = 6;

        private final float loudest;
        private final BooleanSupplier lasts;

        /**
         * Creates the sound.
         *
         * @param machine the machine
         * @param sound the sound
         * @param volume its volume, 0 to 1
         * @param lasts tells whether it goes on
         */
        private Hum(MachineBlockEntity machine, SoundEvent sound, float volume, BooleanSupplier lasts) {
            super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
            this.loudest = volume;
            this.lasts = lasts;
            this.volume = volume;
            x = machine.getBlockPos().getX() + 0.5;
            y = machine.getBlockPos().getY() + 0.5;
            z = machine.getBlockPos().getZ() + 0.5;
        }

        @Override
        public void tick() {
            if (volume < loudest || !lasts.getAsBoolean()) {
                volume -= loudest / FADE_TICKS;
            }
            if (volume <= 0) {
                stop();
            }
        }
    }
}
