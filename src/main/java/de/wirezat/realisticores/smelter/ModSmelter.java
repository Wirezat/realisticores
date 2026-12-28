package de.wirezat.realisticores.smelter;

import de.wirezat.realisticores.RealisticOres;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registries of the crucible and the shaft furnace. */
public final class ModSmelter {
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, RealisticOres.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, RealisticOres.MOD_ID);

    public static final DeferredHolder<RecipeType<?>, RecipeType<SmelterRecipe>> SMELTER_TYPE =
            RECIPE_TYPES.register("smelter", () -> RecipeType.simple(
                    ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "smelter")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SmelterRecipe>> SMELTER_SERIALIZER =
            RECIPE_SERIALIZERS.register("smelter", SmelterRecipe.Serializer::new);

    private ModSmelter() {
    }

    /**
     * Registers the smelter registries on the mod event bus.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        RECIPE_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
    }
}
