package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.impact.ImpactCarver;
import de.wirezat.realisticores.indicator.ModPan;
import de.wirezat.realisticores.metal.Metal;
import de.wirezat.realisticores.placer.Placers;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.PackOutput;
import net.minecraft.data.tags.IntrinsicHolderTagsProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.common.data.BlockTagsProvider;
import net.neoforged.neoforge.common.data.ExistingFileHelper;
import net.neoforged.neoforge.registries.DeferredBlock;

/** Block tags of the mod: common ore and storage tags, tool requirements, soils and carvable rocks. */
final class ModBlockTags extends BlockTagsProvider {
    private static final Map<String, TagKey<Block>> VANILLA_ORES = Map.of("ores/iron", BlockTags.IRON_ORES,
            "ores/copper", BlockTags.COPPER_ORES, "ores/gold", BlockTags.GOLD_ORES);
    private static final List<String> FOREIGN_ROCKS = List.of("alpinewhispers:alpine_gneiss", "create:asurine",
            "create:crimsite", "create:limestone", "create:ochrum", "create:scoria", "create:veridium");

    /**
     * Creates the provider.
     *
     * @param output target pack
     * @param registries registries of the generated pack
     * @param files helper that checks referenced files
     */
    ModBlockTags(PackOutput output, CompletableFuture<HolderLookup.Provider> registries, ExistingFileHelper files) {
        super(output, registries, RealisticOres.MOD_ID, files);
    }

    @Override
    protected void addTags(HolderLookup.Provider registries) {
        for (Resources.Resource resource : Resources.RESOURCES) {
            TagKey<Block> storage = common("storage_blocks/" + resource.storageTag());
            tag(storage).add(resource.block().get());
            tag(Tags.Blocks.STORAGE_BLOCKS).addTag(storage);
            mining(resource.block(), Resources.Tool.PICKAXE, resource.tier(), false);
        }
        for (Metal metal : Metal.values()) {
            TagKey<Block> storage = common("storage_blocks/" + metal.tag());
            tag(storage).add(metal.block().get());
            tag(Tags.Blocks.STORAGE_BLOCKS).addTag(storage);
            mining(metal.block(), Resources.Tool.PICKAXE, Resources.Tier.STONE, false);
        }
        for (Resources.Ore ore : Resources.ORES) {
            ore.tags().forEach(name -> tag(common(name)).add(ore.block().get()));
            VANILLA_ORES.forEach((name, vanilla) -> {
                if (ore.tags().contains(name)) {
                    tag(vanilla).add(ore.block().get());
                }
            });
            mining(ore.block(), ore.tool(), ore.tier(), ore.carved());
        }
        Resources.ORES.stream().flatMap(ore -> ore.tags().stream()).filter(name -> !name.contains(":")).distinct()
                .forEach(name -> tag(Tags.Blocks.ORES).addTag(common(name)));
        for (Resources.Rock rock : Resources.ROCKS) {
            mining(rock.block(), rock.tool(), rock.tier(), rock.carved());
        }
        tag(BlockTags.MINEABLE_WITH_PICKAXE).add(ModBlocks.SMALL_MORKITE_BUD.get(), ModBlocks.MEDIUM_MORKITE_BUD.get(),
                ModBlocks.LARGE_MORKITE_BUD.get(), ModBlocks.MORKITE_CLUSTER.get(), ModBlocks.CRUCIBLE.get(),
                ModBlocks.SHAFT_FURNACE.get(), ModBlocks.PHLEGETHON_FORGE.get(), ModBlocks.TUNDISH.get(),
                ModBlocks.BRONZE_ANVIL.get(), ModBlocks.CHIPPED_BRONZE_ANVIL.get(),
                ModBlocks.DAMAGED_BRONZE_ANVIL.get());
        ModBlocks.MOLDS.values().forEach(mold -> tag(BlockTags.MINEABLE_WITH_PICKAXE).add(mold.get()));
        tag(BlockTags.ANVIL).add(ModBlocks.BRONZE_ANVIL.get(), ModBlocks.CHIPPED_BRONZE_ANVIL.get(),
                ModBlocks.DAMAGED_BRONZE_ANVIL.get());
        tag(BlockTags.BEACON_BASE_BLOCKS).add(ModBlocks.NATURAL_DIAMOND_BLOCK.get());
        tag(BlockTags.BASE_STONE_OVERWORLD).add(ModBlocks.SERPENTINITE.get(), ModBlocks.PERIDOTITE.get(),
                ModBlocks.GABBRO.get(), ModBlocks.NORITE.get());
        List<Block> soils = List.of(ModBlocks.COALY_DIRT.get(), ModBlocks.LIGNITIC_DIRT.get(),
                ModBlocks.COALY_GRASS_BLOCK.get(), ModBlocks.LIGNITIC_GRASS_BLOCK.get(), ModBlocks.OCHRE_DIRT.get(),
                ModBlocks.OCHRE_GRASS_BLOCK.get(), ModBlocks.RED_EARTH.get(), ModBlocks.RED_GRASS_BLOCK.get(),
                ModBlocks.PYROPE_DIRT.get(), ModBlocks.PYROPE_GRASS_BLOCK.get(), ModBlocks.LATERITE_DIRT.get(),
                ModBlocks.LATERITE_GRASS_BLOCK.get());
        List<Block> grass = List.of(ModBlocks.COALY_GRASS_BLOCK.get(), ModBlocks.LIGNITIC_GRASS_BLOCK.get(),
                ModBlocks.OCHRE_GRASS_BLOCK.get(), ModBlocks.RED_GRASS_BLOCK.get(), ModBlocks.PYROPE_GRASS_BLOCK.get(),
                ModBlocks.LATERITE_GRASS_BLOCK.get());
        soils.forEach(block -> {
            tag(BlockTags.DIRT).add(block);
            tag(BlockTags.SNIFFER_DIGGABLE_BLOCK).add(block);
        });
        for (TagKey<Block> spawn : List.of(BlockTags.ANIMALS_SPAWNABLE_ON,
                BlockTags.FOXES_SPAWNABLE_ON, BlockTags.FROGS_SPAWNABLE_ON,
                BlockTags.PARROTS_SPAWNABLE_ON, BlockTags.RABBITS_SPAWNABLE_ON,
                BlockTags.VALID_SPAWN, BlockTags.WOLVES_SPAWNABLE_ON)) {
            grass.forEach(block -> tag(spawn).add(block));
        }
        Placers.all().forEach(placer -> {
            tag(Placers.TAG).add(placer.get());
            tag(BlockTags.MINEABLE_WITH_SHOVEL).add(placer.get());
        });
        impactReplaceable();
        tag(ModPan.PANNABLE).addTag(Tags.Blocks.SANDS).addTag(Tags.Blocks.GRAVELS)
                .addTag(BlockTags.DIRT).addTag(Placers.TAG);
    }

    /**
     * Fills the tag of the blocks impact craters and ley lines rewrite: natural ground and every host rock.
     */
    private void impactReplaceable() {
        IntrinsicHolderTagsProvider.IntrinsicTagAppender<Block> tag = tag(ImpactCarver.REPLACEABLE)
                .addTags(BlockTags.BASE_STONE_OVERWORLD, BlockTags.DIRT, BlockTags.SAND, BlockTags.TERRACOTTA,
                        Tags.Blocks.SANDSTONE_BLOCKS, Tags.Blocks.STONES)
                .add(Blocks.GRAVEL, Blocks.CLAY, Blocks.CALCITE, Blocks.DRIPSTONE_BLOCK, Blocks.SMOOTH_BASALT);
        Resources.ROCKS.stream().map(rock -> rock.block().get())
                .filter(block -> block != ModBlocks.CRYSTAL_PRESS.get() && block != ModBlocks.IMPACT_BRECCIA.get()
                        && block != ModBlocks.IMPACT_MELT_GLASS.get())
                .forEach(tag::add);
        FOREIGN_ROCKS.forEach(id -> tag.addOptional(ResourceLocation.parse(id)));
    }

    /**
     * Adds a block to the tags of its tool, its tool tier and, if carvable, the cave carver.
     *
     * @param block the block
     * @param tool tool that mines it
     * @param tier tool tier it needs
     * @param carved true if cave carvers may cut through it
     */
    private void mining(DeferredBlock<? extends Block> block, Resources.Tool tool, Resources.Tier tier,
            boolean carved) {
        tag(tool == Resources.Tool.PICKAXE ? BlockTags.MINEABLE_WITH_PICKAXE
                : BlockTags.MINEABLE_WITH_SHOVEL).add(block.get());
        if (tier == Resources.Tier.STONE) {
            tag(BlockTags.NEEDS_STONE_TOOL).add(block.get());
        } else if (tier == Resources.Tier.IRON) {
            tag(BlockTags.NEEDS_IRON_TOOL).add(block.get());
        }
        if (carved) {
            tag(BlockTags.OVERWORLD_CARVER_REPLACEABLES).add(block.get());
        }
    }

    /**
     * Names a block tag, common unless the name has a namespace.
     *
     * @param path tag path such as {@code ores/coal}, or a full id such as {@code mythicmetals:ores/carmot}
     * @return the tag {@code c:<path>}, or the tag of the full id
     */
    static TagKey<Block> common(String path) {
        return TagKey.create(Registries.BLOCK, ResourceLocation.parse(path.contains(":") ? path : "c:" + path));
    }
}
