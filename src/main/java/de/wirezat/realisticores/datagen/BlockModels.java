package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.casting.ModCasting;
import de.wirezat.realisticores.casting.Mold;
import de.wirezat.realisticores.casting.MoldBlock;
import de.wirezat.realisticores.casting.TundishBlock;
import de.wirezat.realisticores.fantasy.PrometheumTuberBlock;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.client.model.generators.MultiPartBlockStateBuilder;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * Block states and models of cube blocks, machines, the bronze anvil, morkite crystals, prometheum tubers, molten
 * metals, the tundish and its molds, and item models of block items.
 */
final class BlockModels extends BlockStateProvider {
    private static final List<DeferredBlock<? extends Block>> BUDDING =
            List.of(ModBlocks.MORKITE_BUDDING_COAL, ModBlocks.MORKITE_BUDDING_ANTHRACITE);
    private static final List<DeferredBlock<? extends Block>> BUDS = List.of(ModBlocks.SMALL_MORKITE_BUD,
            ModBlocks.MEDIUM_MORKITE_BUD, ModBlocks.LARGE_MORKITE_BUD, ModBlocks.MORKITE_CLUSTER);
    private static final List<DeferredBlock<? extends Block>> MACHINES =
            List.of(ModBlocks.CRUCIBLE, ModBlocks.SHAFT_FURNACE, ModBlocks.PHLEGETHON_FORGE, ModBlocks.CRYSTAL_PRESS);

    /**
     * Creates the provider.
     *
     * @param output target pack
     * @param files helper that checks the hand-made models the item models point to
     */
    BlockModels(PackOutput output, ExistingFileHelper files) {
        super(output, RealisticOres.MOD_ID, files);
    }

    @Override
    protected void registerStatesAndModels() {
        Set<Block> cubes = Stream.concat(Resources.cubes().stream(), ModBlocks.METAL_BLOCKS.values().stream())
                .map(DeferredBlock::get).collect(Collectors.toSet());
        cubes.forEach(block -> simpleBlockWithItem(block, cubeAll(block)));
        BUDDING.forEach(block -> {
            String name = block.getId().getPath();
            simpleBlockWithItem(block.get(), models().cubeBottomTop(name, modLoc("block/" + name),
                    modLoc("block/" + name + "_top"), modLoc("block/" + name + "_top")));
        });
        BUDS.forEach(bud -> {
            String name = bud.getId().getPath();
            directionalBlock(bud.get(), models().cross(name, modLoc("block/" + name)).renderType("cutout"));
            itemModels().singleTexture(name, mcLoc("item/generated"), "layer0", modLoc("block/" + name));
        });
        MACHINES.forEach(this::machine);
        List.of(ModBlocks.BRONZE_ANVIL, ModBlocks.CHIPPED_BRONZE_ANVIL,
                ModBlocks.DAMAGED_BRONZE_ANVIL).forEach(anvil -> {
            String name = anvil.getId().getPath();
            horizontalBlock(anvil.get(), models().withExistingParent(name, mcLoc("block/template_anvil"))
                    .texture("particle", modLoc("block/bronze_anvil")).texture("body", modLoc("block/bronze_anvil"))
                    .texture("top", modLoc("block/" + name + "_top")), 0);
        });
        ModelFile[] tuber = new ModelFile[PrometheumTuberBlock.MAX_AGE + 1];
        for (int age = 0; age < tuber.length; age++) {
            tuber[age] = models().withExistingParent("prometheum_tuber_stage" + age, mcLoc("block/cross"))
                    .texture("cross", modLoc("block/prometheum_tuber_stage" + age)).renderType("cutout");
        }
        getVariantBuilder(ModBlocks.PROMETHEUM_TUBER.get()).forAllStates(state ->
                ConfiguredModel.builder().modelFile(tuber[state.getValue(PrometheumTuberBlock.AGE)]).build());
        ModelFile molten = models().getBuilder("molten_metal").texture("particle", modLoc("block/molten_still"));
        ModCasting.METALS.forEach(metal -> simpleBlock(
                metal.source().get().defaultFluidState().createLegacyBlock().getBlock(), molten));
        tundish();
        ModBlocks.MOLDS.forEach((mold, block) -> horizontalBlock(block.get(),
                state -> models().getExistingFile(modLoc("block/" + block.getId().getPath()
                        + (mold == Mold.BUCKET && state.getValue(MoldBlock.BUCKET) ? "_with_bucket" : "")))));
        Set<Block> handled = Stream.of(BUDDING, BUDS, MACHINES, List.of(ModBlocks.TUNDISH)).flatMap(List::stream)
                .map(DeferredBlock::get).collect(Collectors.toSet());
        BuiltInRegistries.ITEM.entrySet().stream()
                .filter(entry -> entry.getKey().location().getNamespace().equals(RealisticOres.MOD_ID))
                .filter(entry -> entry.getValue() instanceof BlockItem item && !cubes.contains(item.getBlock())
                        && !handled.contains(item.getBlock()))
                .forEach(entry -> simpleBlockItem(((BlockItem) entry.getValue()).getBlock(),
                        models().getExistingFile(modLoc("block/" + entry.getKey().location().getPath()))));
    }

    /**
     * Adds the block state of a machine with a hand-made model and an item model that shows its moving parts at rest.
     *
     * @param block the machine
     */
    private void machine(DeferredBlock<? extends Block> block) {
        String name = block.getId().getPath();
        horizontalBlock(block.get(), models().getExistingFile(modLoc("block/" + name)));
        simpleBlockItem(block.get(), models().getExistingFile(modLoc("item/" + name + "_resting")));
    }

    /** Adds the block state of the tundish: the vat, its gates while they are closed and the wall of the intake. */
    private void tundish() {
        Map<String, BooleanProperty> parts = new LinkedHashMap<>();
        parts.put("lining", TundishBlock.INTAKE);
        parts.put("gate_left", TundishBlock.GATE_LEFT);
        parts.put("gate_right", TundishBlock.GATE_RIGHT);
        parts.put("bypass_gate_left", TundishBlock.BYPASS_LEFT);
        parts.put("bypass_gate_right", TundishBlock.BYPASS_RIGHT);
        MultiPartBlockStateBuilder builder = getMultipartBuilder(ModBlocks.TUNDISH.get());
        Direction.Plane.HORIZONTAL.forEach(facing -> {
            int turn = ((int) facing.toYRot() + 180) % 360;
            builder.part().modelFile(models().getExistingFile(modLoc("block/tundish"))).rotationY(turn).addModel()
                    .condition(TundishBlock.FACING, facing).end();
            parts.forEach((part, open) -> builder.part()
                    .modelFile(models().getExistingFile(modLoc("block/tundish_" + part))).rotationY(turn).addModel()
                    .condition(TundishBlock.FACING, facing).condition(open, false).end());
        });
        simpleBlockItem(ModBlocks.TUNDISH.get(), models().getExistingFile(modLoc("item/tundish_resting")));
    }
}
