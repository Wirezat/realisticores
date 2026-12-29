package de.wirezat.realisticores;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registry of the mod's map markers. */
public final class ModMapDecorations {
    private static final DeferredRegister<MapDecorationType> DECORATIONS =
            DeferredRegister.create(Registries.MAP_DECORATION_TYPE, RealisticOres.MOD_ID);

    public static final DeferredHolder<MapDecorationType, MapDecorationType> SEARCH_RING =
            DECORATIONS.register("search_ring", id -> new MapDecorationType(id, true, 0xC41D17, true, false));

    private ModMapDecorations() {
    }

    /**
     * Registers the markers on the mod event bus.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        DECORATIONS.register(modBus);
    }
}
