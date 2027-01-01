package de.wirezat.realisticores.client.machine;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.client.machine.StarScene.Cue;
import de.wirezat.realisticores.machine.MachineBlockEntity;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;

/** The sounds of the captive nether star and its grate. Its voice is a ghast played higher. */
final class StarVoice {
    static final String CRACKLE = "grate_crackle";

    private static final float CRACKLE_PITCH = 1.5F;
    private static final float CRACKLE_VOLUME = 0.06F;
    private static final float LOWEST = 0.94F;
    private static final float HIGHEST = 1.06F;
    private static final float HIGHEST_PITCH = 2;

    private StarVoice() {
    }

    /** What a sound expresses. */
    enum Role {
        SCREAM(1.8F, 0.26F, true),
        HURT(2, 0.25F, true),
        RAGE(1.7F, 0.6F, true),
        MOPE(1.5F, 0.8F, true),
        HAPPY(2, 0.8F, true),
        SNORE(1.1F, 1, true),
        SNIFF(1.4F, 1, false),
        COUGH(1.3F, 1, false),
        SHAKE(1.7F, 0.8F, false),
        SPLASH(1.3F, 0.7F, false),
        BUBBLE(1.2F, 1, false),
        CLANK(0.8F, 1, false),
        RAM(1.6F, 0.3F, false),
        ZAP(1.5F, 0.5F, false);

        private final float pitch;
        private final float volume;
        private final boolean voice;

        /**
         * Creates a role.
         *
         * @param pitch how high the sound is played, 1 for unchanged
         * @param volume loudest volume, 0 to 1
         * @param voice whether it fades out when its scene ends
         */
        Role(float pitch, float volume, boolean voice) {
            this.pitch = pitch;
            this.volume = volume;
            this.voice = voice;
        }

        /**
         * Gives how soon the sound may come again while the forge runs.
         *
         * @return shortest time in ticks
         */
        int gap() {
            return voice ? 10 : 3;
        }

        /**
         * Gives the sound.
         *
         * @return its name in {@code sounds.json}
         */
        String entry() {
            return "star_" + name().toLowerCase(Locale.ROOT);
        }
    }

    /**
     * Plays a sound of the star.
     *
     * @param machine the phlegethon forge
     * @param cue the sound
     * @param lasts tells whether its scene goes on
     */
    static void play(MachineBlockEntity machine, Cue cue, BooleanSupplier lasts) {
        Role role = cue.role();
        float pitch = pitch(machine, role.pitch);
        float volume = role.volume * cue.share();
        if (role.voice) {
            Minecraft.getInstance().getSoundManager()
                    .play(new Hum(machine, sound(role.entry()), volume, pitch, lasts));
        } else {
            play(machine, role.entry(), volume, pitch);
        }
    }

    /**
     * Lets the charged grate crackle.
     *
     * @param machine the phlegethon forge
     */
    static void crackle(MachineBlockEntity machine) {
        play(machine, CRACKLE, CRACKLE_VOLUME, pitch(machine, CRACKLE_PITCH));
    }

    /**
     * Plays a sound to its end.
     *
     * @param machine the phlegethon forge
     * @param entry name of the sound in {@code sounds.json}
     * @param volume its volume, 0 to 1
     * @param pitch how high it is played
     */
    private static void play(MachineBlockEntity machine, String entry, float volume, float pitch) {
        machine.getLevel().playLocalSound(machine.getBlockPos(), sound(entry), SoundSource.BLOCKS, volume, pitch,
                false);
    }

    /**
     * Varies how high a sound is played.
     *
     * @param machine the phlegethon forge
     * @param pitch usual pitch
     * @return pitch for this time, at most 2
     */
    private static float pitch(MachineBlockEntity machine, float pitch) {
        return Math.min(HIGHEST_PITCH, pitch * Mth.randomBetween(machine.getLevel().random, LOWEST, HIGHEST));
    }

    /**
     * Finds a sound of the mod.
     *
     * @param entry name in {@code sounds.json}
     * @return the sound
     */
    private static SoundEvent sound(String entry) {
        return SoundEvent.createVariableRangeEvent(
                ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, entry));
    }
}
