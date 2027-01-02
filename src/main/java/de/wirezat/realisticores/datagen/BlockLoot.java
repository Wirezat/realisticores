package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.coal.CoalPiecesBlock;
import de.wirezat.realisticores.fantasy.PrometheumTuberBlock;
import de.wirezat.realisticores.placer.Placers;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;
import net.minecraft.advancements.critereon.ItemPredicate;
import net.minecraft.advancements.critereon.StatePropertiesPredicate;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.loot.BlockLootSubProvider;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.ApplyBonusCount;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.predicates.ExplosionCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemBlockStatePropertyCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.predicates.MatchTool;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;

/** Loot tables of all blocks of the mod. */
final class BlockLoot extends BlockLootSubProvider {
    private static final float BLACKBAND_COAL_CHANCE = 0.25F;
    private static final float OCHRE_CHANCE = 0.15F;
    private static final float PYROPE_CHANCE = 0.05F;

    /**
     * Creates the provider.
     *
     * @param registries registries of the generated pack
     */
    BlockLoot(HolderLookup.Provider registries) {
        super(Set.of(), FeatureFlags.REGISTRY.allFlags(), registries);
    }

    @Override
    protected void generate() {
        Resources.RESOURCES.forEach(resource -> dropSelf(resource.block().get()));
        ModBlocks.METAL_BLOCKS.values().forEach(block -> dropSelf(block.get()));
        dropSelf(ModBlocks.CRUCIBLE.get());
        dropSelf(ModBlocks.SHAFT_FURNACE.get());
        dropSelf(ModBlocks.PHLEGETHON_FORGE.get());
        dropSelf(ModBlocks.TUNDISH.get());
        ModBlocks.MOLDS.values().forEach(mold -> dropSelf(mold.get()));
        dropSelf(ModBlocks.BRONZE_ANVIL.get());
        dropSelf(ModBlocks.CHIPPED_BRONZE_ANVIL.get());
        dropSelf(ModBlocks.DAMAGED_BRONZE_ANVIL.get());
        Resources.ROCKS.stream().map(rock -> rock.block().get())
                .filter(block -> block != ModBlocks.COALY_GRASS_BLOCK.get()
                        && block != ModBlocks.LIGNITIC_GRASS_BLOCK.get() && block != ModBlocks.OCHRE_DIRT.get()
                        && block != ModBlocks.OCHRE_GRASS_BLOCK.get() && block != ModBlocks.RED_GRASS_BLOCK.get()
                        && block != ModBlocks.RUST_STAINED_SHALE.get() && block != ModBlocks.PYROPE_DIRT.get()
                        && block != ModBlocks.PYROPE_GRASS_BLOCK.get() && block != ModBlocks.LATERITE_GRASS_BLOCK.get())
                .forEach(this::dropSelf);
        Placers.all().forEach(placer -> add(placer.get(), block -> createSingleItemTableWithSilkTouch(block,
                Placers.host(block).orElseThrow())));
        add(ModBlocks.COALY_GRASS_BLOCK.get(),
                block -> createSingleItemTableWithSilkTouch(block, ModBlocks.COALY_DIRT.get()));
        add(ModBlocks.LIGNITIC_GRASS_BLOCK.get(),
                block -> createSingleItemTableWithSilkTouch(block, ModBlocks.LIGNITIC_DIRT.get()));
        add(ModBlocks.OCHRE_DIRT.get(), block -> createSingleItemTable(block).withPool(ochre(ItemTags.SHOVELS)));
        add(ModBlocks.OCHRE_GRASS_BLOCK.get(), block -> createSingleItemTableWithSilkTouch(block,
                ModBlocks.OCHRE_DIRT.get()).withPool(ochre(ItemTags.SHOVELS)));
        add(ModBlocks.IRON_SHEEN.get(), noDrop());
        add(ModBlocks.PYROPE_DIRT.get(), block -> createSingleItemTable(block).withPool(pyrope()));
        add(ModBlocks.PYROPE_GRASS_BLOCK.get(), block -> createSingleItemTableWithSilkTouch(block,
                ModBlocks.PYROPE_DIRT.get()).withPool(pyrope()));
        add(ModBlocks.RUST_STAINED_SHALE.get(), block -> createSingleItemTable(block)
                .withPool(ochre(ItemTags.PICKAXES)));
        add(ModBlocks.RED_GRASS_BLOCK.get(), block -> createSingleItemTableWithSilkTouch(block,
                ModBlocks.RED_EARTH.get()));
        add(ModBlocks.LATERITE_GRASS_BLOCK.get(), block -> createSingleItemTableWithSilkTouch(block,
                ModBlocks.LATERITE_DIRT.get()));
        Set<Block> special = Set.of(ModBlocks.BURNING_COAL_SEAM.get(), ModBlocks.BURNING_LIGNITE_SEAM.get(),
                ModBlocks.BLACKBAND_IRONSTONE.get(), ModBlocks.MARBLE_LAPIS_ORE.get(),
                ModBlocks.VEIN_QUARTZ_CINNABAR_ORE.get(), ModBlocks.SINTER_CINNABAR_ORE.get(),
                ModBlocks.BLEACHED_ANDESITE_CINNABAR_ORE.get(), ModBlocks.ASBOLANE_ORE.get(),
                ModBlocks.STELLARITE_ORE.get(), ModBlocks.LEY_RUNITE_ORE.get());
        Set<Block> mothers = Set.of(ModBlocks.MORKITE_BUDDING_COAL.get(), ModBlocks.MORKITE_BUDDING_ANTHRACITE.get(),
                ModBlocks.PROMETHEUM_ROOT_SOIL.get());
        mothers.forEach(block -> add(block, noDrop()));
        Resources.ORES.stream()
                .filter(ore -> !special.contains(ore.block().get()) && !mothers.contains(ore.block().get()))
                .forEach(ore -> add(ore.block().get(), block -> oreDrop(block, ore)));
        add(ModBlocks.MARBLE_LAPIS_ORE.get(), this::createLapisOreDrops);
        add(ModBlocks.VEIN_QUARTZ_CINNABAR_ORE.get(), this::createRedstoneOreDrops);
        add(ModBlocks.SINTER_CINNABAR_ORE.get(), this::createRedstoneOreDrops);
        add(ModBlocks.BLEACHED_ANDESITE_CINNABAR_ORE.get(), this::createRedstoneOreDrops);
        add(ModBlocks.ASBOLANE_ORE.get(), block -> createSingleItemTableWithSilkTouch(block, ModItems.ASBOLANE.get()));
        add(ModBlocks.STELLARITE_ORE.get(),
                block -> createSingleItemTableWithSilkTouch(block, ModItems.STELLARITE_PIECE_RAW.get()));
        add(ModBlocks.LEY_RUNITE_ORE.get(), block -> LootTable.lootTable().withPool(LootPool.lootPool()
                .setRolls(ConstantValue.exactly(1.0F)).add(LootItem.lootTableItem(ModItems.RAW_RUNITE.get()))
                .when(ExplosionCondition.survivesExplosion())));
        add(ModBlocks.DEPLETED_RUNITE_ROCK.get(), noDrop());
        add(ModBlocks.BURNING_COAL_SEAM.get(), block -> burningSeam(block, ModBlocks.COAL_SEAM.get(), Items.COAL));
        add(ModBlocks.BURNING_LIGNITE_SEAM.get(),
                block -> burningSeam(block, ModBlocks.LIGNITE_SEAM.get(), ModItems.LIGNITE.get()));
        add(ModBlocks.BLACKBAND_IRONSTONE.get(), block -> createOreDrop(block, ModItems.RAW_SIDERITE.get())
                .withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                        .add(LootItem.lootTableItem(Items.COAL))
                        .when(doesNotHaveSilkTouch())
                        .when(LootItemRandomChanceCondition.randomChance(BLACKBAND_COAL_CHANCE))
                        .when(ExplosionCondition.survivesExplosion())));
        Stream.of(ModBlocks.SMALL_MORKITE_BUD, ModBlocks.MEDIUM_MORKITE_BUD, ModBlocks.LARGE_MORKITE_BUD)
                .forEach(bud -> add(bud.get(), this::createSilkTouchOnlyTable));
        add(ModBlocks.MORKITE_CLUSTER.get(), this::cluster);
        add(ModBlocks.PROMETHEUM_TUBER.get(), this::tuber);
        for (CoalPiecesBlock pieces : ModBlocks.coalPieces()) {
            add(pieces, this::pieces);
        }
    }

    /**
     * Builds the table of the morkite cluster like the amethyst cluster: itself with silk touch, four crystals with
     * fortune for a cluster harvesting tool, two otherwise.
     *
     * @param block the cluster
     * @return the loot table
     */
    private LootTable.Builder cluster(Block block) {
        Item crystal = ModItems.MORKITE_CRYSTAL.get();
        return createSilkTouchDispatchTable(block, LootItem.lootTableItem(crystal)
                .apply(SetItemCountFunction.setCount(ConstantValue.exactly(4.0F)))
                .apply(ApplyBonusCount.addOreBonusCount(
                        registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE)))
                .when(MatchTool.toolMatches(ItemPredicate.Builder.item().of(ItemTags.CLUSTER_MAX_HARVESTABLES)))
                .otherwise(applyExplosionDecay(block, LootItem.lootTableItem(crystal)
                        .apply(SetItemCountFunction.setCount(ConstantValue.exactly(2.0F))))));
    }

    /**
     * Builds the table of the prometheum tuber: one raw prometheum, only when fully grown.
     *
     * @param block the tuber
     * @return the loot table
     */
    private LootTable.Builder tuber(Block block) {
        return LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(ModItems.RAW_PROMETHEUM.get()))
                .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(
                        StatePropertiesPredicate.Builder.properties().hasProperty(PrometheumTuberBlock.AGE,
                                PrometheumTuberBlock.MAX_AGE)))
                .when(ExplosionCondition.survivesExplosion()));
    }

    /**
     * Builds the extra pool of garnet soil: one pyrope now and then when dug with a shovel.
     *
     * @return pool dropping one pyrope with {@code PYROPE_CHANCE}, only for shovels without silk touch
     */
    private LootPool.Builder pyrope() {
        return LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(ModItems.PYROPE.get()))
                .when(doesNotHaveSilkTouch())
                .when(MatchTool.toolMatches(ItemPredicate.Builder.item().of(ItemTags.SHOVELS)))
                .when(LootItemRandomChanceCondition.randomChance(PYROPE_CHANCE));
    }

    /**
     * Builds the extra pool of a block stained with ochre: one ochre now and then.
     *
     * @param tools tools that bring the ochre out
     * @return pool dropping one ochre with {@code OCHRE_CHANCE}, only for those tools without silk touch
     */
    private LootPool.Builder ochre(TagKey<Item> tools) {
        return LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(ModItems.OCHRE.get()))
                .when(doesNotHaveSilkTouch())
                .when(MatchTool.toolMatches(ItemPredicate.Builder.item().of(tools)))
                .when(LootItemRandomChanceCondition.randomChance(OCHRE_CHANCE));
    }

    /**
     * Builds the table of an ore: the ore itself with silk touch, its mineral otherwise.
     *
     * @param block the ore block
     * @param ore what the ore drops
     * @return the loot table
     */
    private LootTable.Builder oreDrop(Block block, Resources.Ore ore) {
        if (ore.maxDrops() == 1) {
            return createOreDrop(block, ore.drop().asItem());
        }
        return createSilkTouchDispatchTable(block, applyExplosionDecay(block, LootItem.lootTableItem(ore.drop())
                .apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, ore.maxDrops())))
                .apply(ApplyBonusCount.addOreBonusCount(
                        registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE)))));
    }

    /**
     * Builds the table of a burning seam: the unburnt seam with silk touch, its coal otherwise.
     *
     * @param block the burning seam
     * @param seam the seam block dropped with silk touch
     * @param coal the coal dropped otherwise, multiplied by fortune
     * @return the loot table
     */
    private LootTable.Builder burningSeam(Block block, Block seam, Item coal) {
        return LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(seam).when(hasSilkTouch()).otherwise(applyExplosionDecay(block,
                        LootItem.lootTableItem(coal).apply(ApplyBonusCount.addOreBonusCount(
                                registries.lookupOrThrow(Registries.ENCHANTMENT).getOrThrow(Enchantments.FORTUNE)))))));
    }

    /**
     * Builds the table of loose coal: one item per piece lying on the block.
     *
     * @param block the loose coal block
     * @return the loot table
     */
    private LootTable.Builder pieces(Block block) {
        LootItem.Builder<?> entry = LootItem.lootTableItem(((CoalPiecesBlock) block).item());
        for (int count = 2; count <= CoalPiecesBlock.MAX_PIECES; count++) {
            entry.apply(SetItemCountFunction.setCount(ConstantValue.exactly(count))
                    .when(LootItemBlockStatePropertyCondition.hasBlockStateProperties(block).setProperties(
                            StatePropertiesPredicate.Builder.properties().hasProperty(CoalPiecesBlock.PIECES,
                                    count))));
        }
        return LootTable.lootTable().withPool(LootPool.lootPool().setRolls(ConstantValue.exactly(1.0F))
                .add(applyExplosionDecay(block, entry)));
    }

    @Override
    protected Iterable<Block> getKnownBlocks() {
        return BuiltInRegistries.BLOCK.entrySet().stream()
                .filter(entry -> entry.getKey().location().getNamespace().equals(RealisticOres.MOD_ID))
                .map(Map.Entry::getValue).toList();
    }
}
