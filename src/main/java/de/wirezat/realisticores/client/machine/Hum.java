package de.wirezat.realisticores.client.machine;

import de.wirezat.realisticores.machine.MachineBlockEntity;
import java.util.function.BooleanSupplier;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;

/** Long sound of a machine that fades out when its reason ends. */
final class Hum extends AbstractTickableSoundInstance {
    private static final int FADE_TICKS = 6;

    private final float loudest;
    private final BooleanSupplier lasts;

    /**
     * Creates the sound.
     *
     * @param machine the machine
     * @param sound the sound
     * @param volume its volume, 0 to 1
     * @param pitch how high it is played, 1 for unchanged
     * @param lasts tells whether it goes on
     */
    Hum(MachineBlockEntity machine, SoundEvent sound, float volume, float pitch, BooleanSupplier lasts) {
        super(sound, SoundSource.BLOCKS, SoundInstance.createUnseededRandom());
        this.loudest = volume;
        this.lasts = lasts;
        this.volume = volume;
        this.pitch = pitch;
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
