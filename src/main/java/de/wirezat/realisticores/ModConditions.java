package de.wirezat.realisticores;

import com.mojang.serialization.MapCodec;
import de.wirezat.realisticores.ophiolite.RefiningCondition;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Registry of the mod's recipe conditions. */
public final class ModConditions {
    private static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.CONDITION_SERIALIZERS, RealisticOres.MOD_ID);

    static {
        CONDITIONS.register("refining", () -> RefiningCondition.CODEC);
    }

    private ModConditions() {
    }

    /**
     * Registers the conditions on the mod event bus.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        CONDITIONS.register(modBus);
    }
}
