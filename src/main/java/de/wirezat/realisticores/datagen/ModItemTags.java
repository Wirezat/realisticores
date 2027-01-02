package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.ForeignCooking;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.metal.Metal;
import de.wirezat.realisticores.smelter.Recycling;
import de.wirezat.realisticores.smelter.SmelterBlockEntity;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.ItemTagsProvider;
import net.minecraft.data.tags.TagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.ExistingFileHelper;

/** Item tags of the mod: common gem, raw material, ore and storage tags, trim materials, coals and pans. */
final class ModItemTags extends ItemTagsProvider {
    static final TagKey<Item> PANS = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "pans"));

    /**
     * Creates the provider.
     *
     * @param output target pack
     * @param registries registries of the generated pack
     * @param blockTags block tags to copy from
     * @param files helper that checks referenced files
     */
    ModItemTags(PackOutput output, CompletableFuture<HolderLookup.Provider> registries,
            CompletableFuture<TagsProvider.TagLookup<Block>> blockTags, ExistingFileHelper files) {
        super(output, registries, blockTags, RealisticOres.MOD_ID, files);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        for (Resources.Resource resource : Resources.RESOURCES) {
            resource.itemTags().forEach(name -> tag(common(name)).add(resource.item().asItem()));
            copy(ModBlockTags.common("storage_blocks/" + resource.storageTag()),
                    common("storage_blocks/" + resource.storageTag()));
            if (resource.trim() != null) {
                tag(ItemTags.TRIM_MATERIALS).add(resource.item().asItem());
            }
        }
        Resources.RESOURCES.stream().flatMap(resource -> resource.itemTags().stream()).distinct().forEach(name ->
                tag(common(name.substring(0, name.indexOf('/')))).addTag(common(name)));
        for (Resources.Raw raw : Resources.RAWS) {
            raw.itemTags().forEach(name -> tag(common(name)).add(raw.item().asItem()));
            raw.itemTags().stream().filter(name -> !name.contains(":"))
                    .forEach(name -> tag(common("raw_materials")).addTag(common(name)));
        }
        for (Metal metal : Metal.values()) {
            tag(common("ingots/" + metal.tag())).add(metal.ingot().get());
            tag(common("nuggets/" + metal.tag())).add(metal.nugget().get());
            tag(Tags.Items.INGOTS).addTag(common("ingots/" + metal.tag()));
            tag(Tags.Items.NUGGETS).addTag(common("nuggets/" + metal.tag()));
            copy(ModBlockTags.common("storage_blocks/" + metal.tag()), common("storage_blocks/" + metal.tag()));
        }
        tag(common("unobtainium")).add(ModItems.UNOBTAINIUM.get());
        tag(common("mythicmetals:unobtainium")).add(ModItems.UNOBTAINIUM.get());
        tag(common("nuggets/copper")).add(ModItems.COPPER_NUGGET.get());
        tag(Tags.Items.NUGGETS).addTag(common("nuggets/copper"));
        copy(Tags.Blocks.STORAGE_BLOCKS, Tags.Items.STORAGE_BLOCKS);
        Resources.ORES.stream().flatMap(ore -> ore.tags().stream()).distinct()
                .forEach(name -> copy(ModBlockTags.common(name), common(name)));
        copy(Tags.Blocks.ORES, Tags.Items.ORES);
        copy(BlockTags.IRON_ORES, ItemTags.IRON_ORES);
        copy(BlockTags.COPPER_ORES, ItemTags.COPPER_ORES);
        copy(BlockTags.GOLD_ORES, ItemTags.GOLD_ORES);
        copy(BlockTags.DIRT, ItemTags.DIRT);
        copy(BlockTags.ANVIL, ItemTags.ANVIL);
        tag(ItemTags.BEACON_PAYMENT_ITEMS).add(ModItems.NATURAL_DIAMOND.get());
        tag(ItemTags.COALS).add(ModItems.LIGNITE.get(), ModItems.ANTHRACITE.get());
        tag(common("slag")).add(ModItems.SLAG.get());
        tag(common("salts")).add(ModItems.SALT.get());
        tag(SmelterBlockEntity.PHLEGETHON_FUEL).add(Items.BLAZE_ROD);
        tag(Recycling.equipment("iron")).add(Items.IRON_HELMET, Items.IRON_CHESTPLATE, Items.IRON_LEGGINGS,
                Items.IRON_BOOTS, Items.CHAINMAIL_HELMET, Items.CHAINMAIL_CHESTPLATE, Items.CHAINMAIL_LEGGINGS,
                Items.CHAINMAIL_BOOTS, Items.IRON_HORSE_ARMOR, Items.IRON_SWORD, Items.IRON_PICKAXE, Items.IRON_AXE,
                Items.IRON_SHOVEL, Items.IRON_HOE);
        tag(Recycling.equipment("gold")).add(Items.GOLDEN_HELMET, Items.GOLDEN_CHESTPLATE, Items.GOLDEN_LEGGINGS,
                Items.GOLDEN_BOOTS, Items.GOLDEN_HORSE_ARMOR, Items.GOLDEN_SWORD, Items.GOLDEN_PICKAXE,
                Items.GOLDEN_AXE, Items.GOLDEN_SHOVEL, Items.GOLDEN_HOE);
        addOwnCookingOnly();
        ModItems.PANS.forEach(pan -> tag(PANS).add(pan.get()));
        tag(ItemTags.MINING_ENCHANTABLE).addTag(PANS);
        tag(ItemTags.MINING_LOOT_ENCHANTABLE).addTag(PANS);
        tag(ItemTags.VANISHING_ENCHANTABLE).addTag(PANS);
        tag(ItemTags.DURABILITY_ENCHANTABLE).addTag(PANS);
    }

    /** Lists every ore and raw material of the mod that a foreign cooking recipe could take over a common tag. */
    private void addOwnCookingOnly() {
        var ownCookingOnly = tag(ForeignCooking.OWN_COOKING_ONLY);
        Resources.ORES.stream().filter(ore -> !ore.tags().isEmpty())
                .forEach(ore -> ownCookingOnly.add(ore.block().asItem()));
        Resources.RESOURCES.stream().filter(resource -> isRawMaterial(resource.itemTags()))
                .forEach(resource -> ownCookingOnly.add(resource.item().asItem()));
        Resources.RAWS.stream().filter(raw -> isRawMaterial(raw.itemTags()))
                .forEach(raw -> ownCookingOnly.add(raw.item().asItem()));
    }

    /**
     * Tells whether an item with these tags is a raw material.
     *
     * @param itemTags tag names as given in {@link Resources}
     * @return true if one of them is a common raw material tag
     */
    private static boolean isRawMaterial(List<String> itemTags) {
        return itemTags.stream().anyMatch(name -> name.startsWith("raw_materials/"));
    }

    /**
     * Names an item tag, common unless the name has a namespace.
     *
     * @param path tag path such as {@code gems/peridot}, or a full id such as {@code mythicmetals:raw_materials/carmot}
     * @return the tag {@code c:<path>}, or the tag of the full id
     */
    private static TagKey<Item> common(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.parse(path.contains(":") ? path : "c:" + path));
    }
}
