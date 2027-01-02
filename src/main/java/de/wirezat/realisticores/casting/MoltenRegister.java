package de.wirezat.realisticores.casting;

import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.FlowingFluid;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Registries of the molten metals in the namespace of one mod. */
final class MoltenRegister {
    private final String modId;
    private final DeferredRegister<FluidType> types;
    private final DeferredRegister<Fluid> fluids;
    private final DeferredRegister.Blocks blocks;
    private final DeferredRegister.Items items;

    /**
     * What belongs to a molten metal in the world.
     *
     * @param type fluid type
     * @param source resting liquid
     * @param flowing running liquid
     * @param block the liquid as a block
     * @param bucket bucket full of it
     */
    record Parts(Supplier<FluidType> type, Supplier<FlowingFluid> source, Supplier<FlowingFluid> flowing,
            Supplier<? extends LiquidBlock> block, Supplier<BucketItem> bucket) {
    }

    /**
     * Creates empty registries.
     *
     * @param modId namespace of everything in them
     */
    MoltenRegister(String modId) {
        this.modId = modId;
        types = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, modId);
        fluids = DeferredRegister.create(Registries.FLUID, modId);
        blocks = DeferredRegister.createBlocks(modId);
        items = DeferredRegister.createItems(modId);
    }

    /**
     * Registers type, liquids, block and bucket of a metal.
     *
     * @param id name of the metal
     * @param tag name of the metal in the common tags
     * @param castItems items it turns into
     * @return the metal
     */
    MoltenMetal metal(String id, String tag, Supplier<CastItems> castItems) {
        String name = "molten_" + id;
        Parts[] self = new Parts[1];
        DeferredHolder<FluidType, FluidType> type =
                types.register(name, () -> new MoltenFluidType("block." + modId + "." + name));
        DeferredHolder<Fluid, FlowingFluid> source = fluids.register(name, () -> new MoltenFluid.Source(() -> self[0]));
        DeferredHolder<Fluid, FlowingFluid> flowing =
                fluids.register("flowing_" + name, () -> new MoltenFluid.Flowing(() -> self[0]));
        DeferredBlock<MoltenBlock> block = blocks.register(name,
                () -> new MoltenBlock(source.get(), BlockBehaviour.Properties.ofFullCopy(Blocks.LAVA)));
        DeferredItem<BucketItem> bucket = items.register(name + "_bucket", () -> new BucketItem(source.get(),
                new Item.Properties().craftRemainder(Items.BUCKET).stacksTo(1)));
        self[0] = new Parts(type, source, flowing, block, bucket);
        return new MoltenMetal(id, tag, castItems, source);
    }

    /**
     * Connects the registries with a mod.
     *
     * @param modBus event bus of the mod
     */
    void register(IEventBus modBus) {
        types.register(modBus);
        fluids.register(modBus);
        blocks.register(modBus);
        items.register(modBus);
    }
}
