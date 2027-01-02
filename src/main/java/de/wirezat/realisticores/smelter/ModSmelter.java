package de.wirezat.realisticores.smelter;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.machine.MeltColor;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/** Registries of the crucible, the shaft furnace and the phlegethon forge. */
public final class ModSmelter {
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RealisticOres.MOD_ID);
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, RealisticOres.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES =
            DeferredRegister.create(Registries.RECIPE_TYPE, RealisticOres.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, RealisticOres.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SmelterBlockEntity>> SMELTER_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("smelter", () -> BlockEntityType.Builder.of(SmelterBlockEntity::new,
                    ModBlocks.CRUCIBLE.get(), ModBlocks.SHAFT_FURNACE.get(), ModBlocks.PHLEGETHON_FORGE.get())
                    .build(null));
    public static final DeferredHolder<MenuType<?>, MenuType<SmelterMenu>> SMELTER_MENU =
            MENUS.register("smelter", () -> IMenuTypeExtension.create(SmelterMenu::new));
    public static final DeferredHolder<RecipeType<?>, RecipeType<SmelterRecipe>> SMELTER_TYPE =
            RECIPE_TYPES.register("smelter", () -> RecipeType.simple(
                    ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "smelter")));
    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<SmelterRecipe>> SMELTER_SERIALIZER =
            RECIPE_SERIALIZERS.register("smelter", SmelterRecipe.Serializer::new);

    public static final DataMapType<Item, MeltColor> MELT_COLORS = DataMapType.builder(
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "melt_color"), Registries.ITEM, MeltColor.CODEC)
            .synced(MeltColor.CODEC, true).build();
    public static final DataMapType<Fluid, MeltsIn> MELTS_IN = DataMapType.builder(
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "melts_in"), Registries.FLUID, MeltsIn.CODEC)
            .synced(MeltsIn.CODEC, true).build();

    private ModSmelter() {
    }

    /**
     * Gives the block of a furnace.
     *
     * @param station the furnace
     * @return its block
     */
    public static SmelterBlock block(Station station) {
        return (switch (station) {
            case CRUCIBLE -> ModBlocks.CRUCIBLE;
            case SHAFT_FURNACE -> ModBlocks.SHAFT_FURNACE;
            case PHLEGETHON_FORGE -> ModBlocks.PHLEGETHON_FORGE;
        }).get();
    }

    /**
     * Registers the smelter registries, the data maps and the item and fluid handlers on the mod event bus.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        BLOCK_ENTITIES.register(modBus);
        MENUS.register(modBus);
        RECIPE_TYPES.register(modBus);
        RECIPE_SERIALIZERS.register(modBus);
        modBus.addListener((RegisterDataMapTypesEvent event) -> {
            event.register(MELT_COLORS);
            event.register(MELTS_IN);
        });
        modBus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, SMELTER_BLOCK_ENTITY.get(),
                    (smelter, side) -> SmelterSides.handlerFor(smelter.inventory(), side,
                            smelter.getBlockState().getValue(SmelterBlock.FACING)));
            event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, SMELTER_BLOCK_ENTITY.get(),
                    SmelterBlockEntity::fluidHandler);
        });
    }
}
