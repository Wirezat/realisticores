package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.fantasy.PrometheumTuberBlock;
import de.wirezat.realisticores.smelter.SmelterBlock;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.data.PackOutput;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;

/**
 * Block states and models of cube blocks, smelters, the bronze anvil, morkite crystals and prometheum tubers, and item
 * models of block items.
 */
final class BlockModels extends BlockStateProvider {
    private static final List<DeferredBlock<? extends Block>> BUDDING =
            List.of(ModBlocks.MORKITE_BUDDING_COAL, ModBlocks.MORKITE_BUDDING_ANTHRACITE);
    private static final List<DeferredBlock<? extends Block>> BUDS = List.of(ModBlocks.SMALL_MORKITE_BUD,
            ModBlocks.MEDIUM_MORKITE_BUD, ModBlocks.LARGE_MORKITE_BUD, ModBlocks.MORKITE_CLUSTER);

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
        smelter(ModBlocks.CRUCIBLE);
        smelter(ModBlocks.SHAFT_FURNACE);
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
        Set<Block> handled = Stream.concat(BUDDING.stream(), BUDS.stream()).map(DeferredBlock::get)
                .collect(Collectors.toSet());
        BuiltInRegistries.ITEM.entrySet().stream()
                .filter(entry -> entry.getKey().location().getNamespace().equals(RealisticOres.MOD_ID))
                .filter(entry -> entry.getValue() instanceof BlockItem item && !cubes.contains(item.getBlock())
                        && !handled.contains(item.getBlock()))
                .forEach(entry -> simpleBlockItem(((BlockItem) entry.getValue()).getBlock(),
                        models().getExistingFile(modLoc("block/" + entry.getKey().location().getPath()))));
    }

    /**
     * Adds the block state and both models of a smelter, whose front and top change while it burns.
     *
     * @param block the smelter
     */
    private void smelter(DeferredBlock<SmelterBlock> block) {
        String name = block.getId().getPath();
        ModelFile idle = smelterModel(name, "");
        ModelFile lit = smelterModel(name, "_lit");
        horizontalBlock(block.get(), state -> state.getValue(SmelterBlock.LIT) ? lit : idle);
    }

    /**
     * Adds one model of a smelter.
     *
     * @param name block id
     * @param suffix suffix of the model and its front and top textures, empty while idle
     * @return the model
     */
    private ModelFile smelterModel(String name, String suffix) {
        String texture = "block/" + name;
        return models().orientableWithBottom(name + suffix, modLoc(texture + "_side"),
                modLoc(texture + "_front" + suffix), modLoc(texture + "_side"), modLoc(texture + "_top" + suffix));
    }
}
