package de.wirezat.realisticores;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.particles.ColorParticleOption;
import net.minecraft.core.particles.ParticleType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registry of the mod's particles. */
public final class ModParticles {
    private static final DeferredRegister<ParticleType<?>> PARTICLES =
            DeferredRegister.create(Registries.PARTICLE_TYPE, RealisticOres.MOD_ID);

    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> GLITTER =
            colored("glitter");
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> SPARK = colored("spark");
    public static final DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> VAPOR = colored("vapor");

    private ModParticles() {
    }

    /**
     * Registers a particle with a colour that keeps to the particle settings of the player.
     *
     * @param name id of the particle
     * @return the registered particle
     */
    private static DeferredHolder<ParticleType<?>, ParticleType<ColorParticleOption>> colored(String name) {
        return PARTICLES.register(name, () -> new ParticleType<>(false) {
            @Override
            public MapCodec<ColorParticleOption> codec() {
                return ColorParticleOption.codec(this);
            }

            @Override
            public StreamCodec<? super RegistryFriendlyByteBuf, ColorParticleOption> streamCodec() {
                return ColorParticleOption.streamCodec(this);
            }
        });
    }

    /**
     * Registers the particles on the mod event bus.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        PARTICLES.register(modBus);
    }
}
