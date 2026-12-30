package de.wirezat.realisticores.advancement;

import de.wirezat.realisticores.RealisticOres;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registry of the mod's advancement triggers. */
public final class ModTriggers {
    private static final DeferredRegister<CriterionTrigger<?>> TRIGGERS =
            DeferredRegister.create(Registries.TRIGGER_TYPE, RealisticOres.MOD_ID);

    public static final DeferredHolder<CriterionTrigger<?>, MinedBlockTrigger> BLOCK_MINED =
            TRIGGERS.register("block_mined", MinedBlockTrigger::new);

    private ModTriggers() {
    }

    /**
     * Registers the triggers on the mod event bus.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        TRIGGERS.register(modBus);
    }
}
