package de.wirezat.realisticores;

import de.wirezat.realisticores.bogiron.BogSurfaceFeature;
import de.wirezat.realisticores.coal.LooseCoalFeature;
import de.wirezat.realisticores.fantasy.PrometheumRootsFeature;
import de.wirezat.realisticores.laterite.LateriteSurfaceFeature;
import de.wirezat.realisticores.mafic.MaficPiecesFeature;
import de.wirezat.realisticores.placer.PlacerFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registry of the mod's world generation features. */
public final class ModFeatures {
    private static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, RealisticOres.MOD_ID);

    static {
        FEATURES.register("loose_coal", LooseCoalFeature::new);
        FEATURES.register("bog_surface", BogSurfaceFeature::new);
        FEATURES.register("placer", PlacerFeature::new);
        FEATURES.register("laterite_surface", LateriteSurfaceFeature::new);
        FEATURES.register("mafic_pieces", MaficPiecesFeature::new);
        FEATURES.register("prometheum_roots", PrometheumRootsFeature::new);
    }

    private ModFeatures() {
    }

    /**
     * Registers the features on the mod event bus.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        FEATURES.register(modBus);
    }
}
