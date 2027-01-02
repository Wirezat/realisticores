package de.wirezat.realisticores.casting;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.metal.Metal;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/** Registries of the molten metals and of the tundish and its molds. */
public final class ModCasting {
    private static final DeferredRegister<FluidType> TYPES =
            DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, RealisticOres.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS =
            DeferredRegister.create(Registries.FLUID, RealisticOres.MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RealisticOres.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RealisticOres.MOD_ID);
    private static final Set<Metal> SOLID =
            EnumSet.of(Metal.TUNGSTEN, Metal.MOLYBDENUM, Metal.MANGANESE, Metal.CHROMIUM, Metal.ARSENIC);

    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, RealisticOres.MOD_ID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<TundishBlockEntity>> TUNDISH_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("tundish", () -> BlockEntityType.Builder.of(TundishBlockEntity::new,
                    ModBlocks.TUNDISH.get()).build(null));
    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<MoldBlockEntity>> MOLD_BLOCK_ENTITY =
            BLOCK_ENTITIES.register("mold", () -> BlockEntityType.Builder.of(MoldBlockEntity::new,
                    ModBlocks.MOLDS.values().stream().map(DeferredBlock::get).toArray(Block[]::new)).build(null));
    public static final DataMapType<Fluid, CastItems> CAST_ITEMS = DataMapType.builder(
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "cast_items"), Registries.FLUID,
            CastItems.CODEC).synced(CastItems.CODEC, true).build();
    public static final List<MoltenMetal> METALS = metals();

    private ModCasting() {
    }

    /**
     * Registers copper, gold, iron and every metal of the mod that melts.
     *
     * @return the metals in tab order
     */
    private static List<MoltenMetal> metals() {
        List<MoltenMetal> metals = new ArrayList<>(List.of(
                metal("copper", "copper",
                        () -> new CastItems(ModItems.COPPER_NUGGET.get(), Items.COPPER_INGOT, Items.COPPER_BLOCK)),
                metal("gold", "gold", () -> new CastItems(Items.GOLD_NUGGET, Items.GOLD_INGOT, Items.GOLD_BLOCK)),
                metal("iron", "iron", () -> new CastItems(Items.IRON_NUGGET, Items.IRON_INGOT, Items.IRON_BLOCK))));
        Arrays.stream(Metal.values()).filter(metal -> !SOLID.contains(metal))
                .map(metal -> metal(metal.id(), metal.tag(), () -> new CastItems(metal.nugget().get(),
                        metal.ingot().get(), metal.block().asItem()))).forEach(metals::add);
        return List.copyOf(metals);
    }

    /**
     * Registers type, liquids, block and bucket of a metal.
     *
     * @param id name of the metal
     * @param tag name of the metal in the common tags
     * @param items items it turns into
     * @return the metal
     */
    private static MoltenMetal metal(String id, String tag, Supplier<CastItems> items) {
        String name = "molten_" + id;
        MoltenMetal[] self = new MoltenMetal[1];
        DeferredHolder<FluidType, FluidType> type = TYPES.register(name,
                () -> new MoltenFluidType("block." + RealisticOres.MOD_ID + "." + name));
        DeferredHolder<Fluid, FlowingFluid> source = FLUIDS.register(name, () -> new MoltenFluid.Source(() -> self[0]));
        DeferredHolder<Fluid, FlowingFluid> flowing =
                FLUIDS.register("flowing_" + name, () -> new MoltenFluid.Flowing(() -> self[0]));
        DeferredBlock<MoltenBlock> block = BLOCKS.register(name,
                () -> new MoltenBlock(source.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.LAVA)));
        DeferredItem<BucketItem> bucket = ITEMS.register(name + "_bucket", () -> new BucketItem(source.get(),
                new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
        self[0] = new MoltenMetal(id, tag, items, type, source, flowing, block, bucket);
        return self[0];
    }

    /**
     * Finds the metal of a liquid.
     *
     * @param fluid resting liquid
     * @return the metal, empty for any other liquid
     */
    public static Optional<MoltenMetal> metalOf(Fluid fluid) {
        return METALS.stream().filter(metal -> metal.source().get() == fluid).findFirst();
    }

    /** Lets every molten metal turn to stone in water like lava. */
    private static void addInteractions() {
        METALS.forEach(metal -> FluidInteractionRegistry.addInteraction(metal.type().get(),
                new FluidInteractionRegistry.InteractionInformation(NeoForgeMod.WATER_TYPE.value(),
                        state -> (state.isSource() ? Blocks.OBSIDIAN : Blocks.COBBLESTONE).defaultBlockState())));
    }

    /**
     * Registers the molten metals, the tundish and the molds with their item and fluid handlers on the mod event bus.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        FLUIDS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        BLOCK_ENTITIES.register(modBus);
        modBus.addListener((RegisterCapabilitiesEvent event) -> {
            event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, TUNDISH_BLOCK_ENTITY.get(),
                    TundishBlockEntity::fluidHandler);
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, TUNDISH_BLOCK_ENTITY.get(),
                    TundishBlockEntity::itemHandler);
            event.registerBlockEntity(Capabilities.ItemHandler.BLOCK, MOLD_BLOCK_ENTITY.get(),
                    (mold, side) -> mold.items());
        });
        modBus.addListener((RegisterDataMapTypesEvent event) -> event.register(CAST_ITEMS));
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(ModCasting::addInteractions));
    }
}
