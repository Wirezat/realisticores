package de.wirezat.realisticores;

import de.wirezat.realisticores.bogiron.BogOreBlock;
import de.wirezat.realisticores.bogiron.IronSheenBlock;
import de.wirezat.realisticores.casting.Mold;
import de.wirezat.realisticores.casting.MoldBlock;
import de.wirezat.realisticores.casting.TundishBlock;
import de.wirezat.realisticores.coal.BurningSeamBlock;
import de.wirezat.realisticores.coal.CoalPiecesBlock;
import de.wirezat.realisticores.coal.CoalyDirtBlock;
import de.wirezat.realisticores.coal.CoalyGrassBlock;
import de.wirezat.realisticores.fantasy.BuddingMorkiteBlock;
import de.wirezat.realisticores.fantasy.PrometheumRootSoilBlock;
import de.wirezat.realisticores.fantasy.PrometheumTuberBlock;
import de.wirezat.realisticores.impact.StellariteOreBlock;
import de.wirezat.realisticores.ley.DepletedRuniteBlock;
import de.wirezat.realisticores.ley.LunarOreBlock;
import de.wirezat.realisticores.ley.RuniteOreBlock;
import de.wirezat.realisticores.ley.VerglasCrustBlock;
import de.wirezat.realisticores.metal.Metal;
import de.wirezat.realisticores.ore.OreDefinition;
import de.wirezat.realisticores.placer.PlacerBlock;
import de.wirezat.realisticores.press.CrystalPressBlock;
import de.wirezat.realisticores.smelter.SmelterBlock;
import de.wirezat.realisticores.smelter.Station;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Stream;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.AmethystClusterBlock;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.RedStoneOreBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registry of the mod's blocks and their block items. */
public final class ModBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(RealisticOres.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RealisticOres.MOD_ID);
    private static final List<DeferredItem<? extends Item>> BLOCK_ITEMS = new ArrayList<>();
    private static final ColorRGBA GRAVEL_DUST = new ColorRGBA(-8356741);
    private static final ColorRGBA SAND_DUST = new ColorRGBA(14406560);

    public static final DeferredBlock<Block> KIMBERLITE =
            register("kimberlite", BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE));
    public static final DeferredBlock<Block> KIMBERLITE_BRECCIA =
            register("kimberlite_breccia", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE));
    public static final DeferredBlock<Block> VOLCANICLASTIC_KIMBERLITE =
            register("volcaniclastic_kimberlite",
                    BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF).strength(1.0F, 3.0F));
    public static final DeferredBlock<Block> WEATHERED_KIMBERLITE =
            register("weathered_kimberlite", BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY));
    public static final DeferredBlock<Block> SERPENTINIZED_KIMBERLITE =
            register("serpentinized_kimberlite",
                    BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(1.2F, 4.0F));
    public static final DeferredBlock<Block> PERIDOTITE =
            register("peridotite", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.5F, 9.0F));

    public static final DeferredBlock<Block> PERIDOT_ORE = registerOre("peridot_ore", "peridot",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).strength(3.5F, 9.0F));

    public static final DeferredBlock<Block> KIMBERLITE_DIAMOND_ORE = registerOre("kimberlite_diamond_ore", "diamond",
            BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE).strength(4.0F, 9.0F));

    public static final DeferredBlock<Block> KIMBERLITE_GRAPHITE_ORE =
            registerOre("kimberlite_graphite_ore", "graphite", BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE));

    public static final DeferredBlock<Block> KIMBERLITE_BORT_ORE = registerOre("kimberlite_bort_ore", "bort",
            BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE));

    public static final DeferredBlock<Block> GRAPHITE_BLOCK =
            register("graphite_block", BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_BLOCK));
    public static final DeferredBlock<Block> NATURAL_DIAMOND_BLOCK =
            register("natural_diamond_block", BlockBehaviour.Properties.ofFullCopy(Blocks.DIAMOND_BLOCK));
    public static final DeferredBlock<Block> BORT_BLOCK = register("bort_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.STONE));
    public static final DeferredBlock<Block> PERIDOT_BLOCK = register("peridot_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.EMERALD_BLOCK).mapColor(MapColor.COLOR_LIGHT_GREEN));
    public static final DeferredBlock<Block> PYROPE_BLOCK = register("pyrope_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.EMERALD_BLOCK).mapColor(MapColor.COLOR_RED));
    public static final DeferredBlock<Block> CHROMITE_BLOCK = register("chromite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> ILMENITE_BLOCK = register("ilmenite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.COLOR_GRAY));

    public static final DeferredBlock<Block> COAL_SEAM = registerOre("coal_seam", "coal",
            BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_ORE).mapColor(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> LIGNITE_SEAM = registerOre("lignite_seam", "lignite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_ORE).mapColor(MapColor.COLOR_BROWN).strength(1.5F, 2.0F));
    public static final DeferredBlock<Block> ANTHRACITE_SEAM = registerOre("anthracite_seam", "anthracite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_ORE).mapColor(MapColor.COLOR_BLACK).strength(4.0F, 4.0F));
    public static final DeferredBlock<Block> FIRECLAY = register("fireclay",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY).mapColor(MapColor.SAND));
    public static final DeferredBlock<Block> SHALE = register("shale",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_GRAY).strength(1.2F, 4.0F));
    public static final DeferredBlock<Block> BLACK_SHALE = register("black_shale",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_BLACK).strength(1.2F, 4.0F));
    public static final DeferredBlock<Block> MUDSTONE = register("mudstone",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_LIGHT_GRAY)
                    .strength(1.0F, 3.0F));
    public static final DeferredBlock<BurningSeamBlock> BURNING_COAL_SEAM =
            withItem("burning_coal_seam", BurningSeamBlock::new,
                    burning(BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_ORE).mapColor(MapColor.COLOR_ORANGE)));
    public static final DeferredBlock<BurningSeamBlock> BURNING_LIGNITE_SEAM =
            withItem("burning_lignite_seam", BurningSeamBlock::new,
                    burning(BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_ORE).mapColor(MapColor.COLOR_ORANGE)
                            .strength(1.5F, 2.0F)));
    public static final DeferredBlock<Block> CLINKER = register("clinker",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_RED).strength(2.0F, 5.0F));
    public static final DeferredBlock<Block> LIGNITE_BLOCK = register("lignite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_BLOCK).mapColor(MapColor.COLOR_BROWN));
    public static final DeferredBlock<Block> ANTHRACITE_BLOCK =
            register("anthracite_block", BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_BLOCK));

    public static final DeferredBlock<Block> SHALE_IRONSTONE_ORE = register("shale_ironstone_ore",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_GRAY).strength(3.0F, 3.0F));
    public static final DeferredBlock<Block> MUDSTONE_IRONSTONE_ORE = register("mudstone_ironstone_ore",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_LIGHT_GRAY)
                    .strength(2.5F, 3.0F));
    public static final DeferredBlock<Block> BLACKBAND_IRONSTONE = register("blackband_ironstone",
            BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_ORE).mapColor(MapColor.COLOR_BLACK).strength(3.0F, 3.0F));
    public static final DeferredBlock<Block> RUST_STAINED_SHALE = register("rust_stained_shale",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(1.2F, 4.0F));
    public static final DeferredBlock<Block> RAW_SIDERITE_BLOCK = register("raw_siderite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.TERRACOTTA_BROWN));
    public static final DeferredBlock<Block> RAW_URANIUM_BLOCK = register("raw_uranium_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> PYRITE_BLOCK = register("pyrite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.GOLD));
    public static final DeferredBlock<Block> SAL_AMMONIAC_BLOCK = register("sal_ammoniac_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.TERRACOTTA_WHITE)
                    .sound(SoundType.CALCITE));

    public static final DeferredBlock<Block> SANDSTONE_URANIUM_ORE = registerOre("sandstone_uranium_ore", "uranium",
            BlockBehaviour.Properties.ofFullCopy(Blocks.SANDSTONE).strength(3.0F, 3.0F));
    public static final DeferredBlock<Block> BLACK_SHALE_PYRITE_ORE = registerOre("black_shale_pyrite_ore", "pyrite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_BLACK).strength(1.5F, 4.0F));
    public static final DeferredBlock<Block> SAL_AMMONIAC_CRUST = registerOre("sal_ammoniac_crust", "sal_ammoniac",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.TERRACOTTA_WHITE));

    public static final DeferredBlock<Block> PORPHYRY = register("porphyry",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE).mapColor(MapColor.TERRACOTTA_LIGHT_GRAY));
    public static final DeferredBlock<Block> POTASSIC_PORPHYRY = register("potassic_porphyry",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE).mapColor(MapColor.TERRACOTTA_PINK));
    public static final DeferredBlock<Block> PHYLLIC_ROCK = register("phyllic_rock",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(1.2F, 4.0F));
    public static final DeferredBlock<Block> PROPYLITE = register("propylite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_GREEN));
    public static final DeferredBlock<Block> GOSSAN = register("gossan",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(1.0F, 3.0F));
    public static final DeferredBlock<Block> BLEACHED_PORPHYRY = register("bleached_porphyry",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(1.0F, 3.0F));
    public static final DeferredBlock<Block> TOURMALINE_BRECCIA = register("tourmaline_breccia",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_BLACK).strength(2.0F, 6.0F));

    public static final DeferredBlock<Block> MALACHITE_ORE = registerOre("malachite_ore", "malachite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(1.5F, 3.0F));
    public static final DeferredBlock<Block> AZURITE_ORE = registerOre("azurite_ore", "azurite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(1.5F, 3.0F));
    public static final DeferredBlock<Block> LEACHED_CHALCOPYRITE_ORE = registerOre("leached_chalcopyrite_ore",
            "chalcopyrite", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(2.0F, 3.0F));
    public static final DeferredBlock<Block> POTASSIC_CHALCOPYRITE_ORE = registerOre("potassic_chalcopyrite_ore",
            "chalcopyrite", BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE).mapColor(MapColor.TERRACOTTA_PINK)
                    .strength(3.0F, 6.0F));
    public static final DeferredBlock<Block> PHYLLIC_CHALCOPYRITE_ORE = registerOre("phyllic_chalcopyrite_ore",
            "chalcopyrite", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(2.0F, 4.0F));
    public static final DeferredBlock<Block> BRECCIA_CHALCOPYRITE_ORE = registerOre("breccia_chalcopyrite_ore",
            "chalcopyrite", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_BLACK)
                    .strength(3.0F, 6.0F));
    public static final DeferredBlock<Block> PHYLLIC_PYRITE_ORE = registerOre("phyllic_pyrite_ore", "pyrite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(2.0F, 4.0F));
    public static final DeferredBlock<Block> MOLYBDENITE_ORE = registerOre("molybdenite_ore", "molybdenite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE).mapColor(MapColor.TERRACOTTA_PINK)
                    .strength(3.0F, 6.0F));
    public static final DeferredBlock<Block> GOSSAN_GOLD_ORE = registerOre("gossan_gold_ore", "gossan_gold",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(1.5F, 3.0F));
    public static final DeferredBlock<Block> MALACHITE_BLOCK = register("malachite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.EMERALD));
    public static final DeferredBlock<Block> AZURITE_BLOCK = register("azurite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.LAPIS));
    public static final DeferredBlock<Block> CHALCOPYRITE_BLOCK = register("chalcopyrite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.GOLD));
    public static final DeferredBlock<Block> MOLYBDENITE_BLOCK = register("molybdenite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.COLOR_GRAY));
    public static final DeferredBlock<Block> CHALCOCITE_ORE = registerOre("chalcocite_ore", "chalcocite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(2.0F, 4.0F));
    public static final DeferredBlock<Block> CHALCOCITE_BLOCK = register("chalcocite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> TOURMALINE_BLOCK = register("tourmaline_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.EMERALD_BLOCK).mapColor(MapColor.COLOR_BLACK));

    public static final DeferredBlock<CoalPiecesBlock> COAL_PIECES =
            registerPieces("coal_pieces", MapColor.COLOR_BLACK, () -> Items.COAL);
    public static final DeferredBlock<CoalPiecesBlock> LIGNITE_PIECES =
            registerPieces("lignite_pieces", MapColor.COLOR_BROWN, ModItems.LIGNITE);
    public static final DeferredBlock<CoalPiecesBlock> ANTHRACITE_PIECES =
            registerPieces("anthracite_pieces", MapColor.COLOR_BLACK, ModItems.ANTHRACITE);

    public static final DeferredBlock<CoalyDirtBlock> COALY_DIRT = withItem("coaly_dirt", CoalyDirtBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).mapColor(MapColor.COLOR_GRAY));
    public static final DeferredBlock<CoalyDirtBlock> LIGNITIC_DIRT = withItem("lignitic_dirt", CoalyDirtBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).mapColor(MapColor.PODZOL));
    public static final DeferredBlock<CoalyGrassBlock> COALY_GRASS_BLOCK = withItem("coaly_grass_block",
            props -> new CoalyGrassBlock(COALY_DIRT, 0x626248, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK).mapColor(MapColor.COLOR_GRAY));
    public static final DeferredBlock<CoalyDirtBlock> PYROPE_DIRT = withItem("pyrope_dirt", CoalyDirtBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).mapColor(MapColor.DIRT));
    public static final DeferredBlock<CoalyGrassBlock> PYROPE_GRASS_BLOCK = withItem("pyrope_grass_block",
            props -> new CoalyGrassBlock(PYROPE_DIRT, 0x91BD59, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK).mapColor(MapColor.GRASS));
    public static final DeferredBlock<CoalyGrassBlock> LIGNITIC_GRASS_BLOCK = withItem("lignitic_grass_block",
            props -> new CoalyGrassBlock(LIGNITIC_DIRT, 0x8A6C3A, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK).mapColor(MapColor.PODZOL));

    public static final DeferredBlock<BogOreBlock> BOG_IRON_ORE = registerBogOre("bog_iron_ore", "bog_iron",
            BlockBehaviour.Properties.ofFullCopy(Blocks.COARSE_DIRT).mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(1.0F, 1.0F).sound(SoundType.GRAVEL));
    public static final DeferredBlock<Block> GRASSY_BOG_IRON_ORE = registerOre("grassy_bog_iron_ore", "bog_iron",
            BlockBehaviour.Properties.ofFullCopy(Blocks.COARSE_DIRT).mapColor(MapColor.GRASS).strength(1.0F, 1.0F)
                    .sound(SoundType.GRASS));
    public static final DeferredBlock<BogOreBlock> LAKE_IRON_ORE = registerBogOre("lake_iron_ore", "lake_iron",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY).mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(0.8F, 1.0F).sound(SoundType.GRAVEL));
    public static final DeferredBlock<Block> WAD_ORE = registerOre("wad_ore", "wad",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY).mapColor(MapColor.COLOR_BLACK)
                    .strength(0.8F, 1.0F).sound(SoundType.MUD));
    public static final DeferredBlock<Block> CLAY_IRONSTONE_ORE = register("clay_ironstone_ore",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY).mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(1.2F, 1.0F).sound(SoundType.GRAVEL));
    public static final DeferredBlock<Block> VIVIANITE_ORE = registerOre("vivianite_ore", "vivianite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY).mapColor(MapColor.COLOR_BLUE)
                    .strength(0.8F, 1.0F).sound(SoundType.GRAVEL));
    public static final DeferredBlock<Block> MUD_PYRITE_ORE = registerOre("mud_pyrite_ore", "pyrite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY).mapColor(MapColor.COLOR_GRAY)
                    .strength(0.8F, 1.0F).sound(SoundType.MUD));
    public static final DeferredBlock<Block> RAW_LIMONITE_BLOCK = register("raw_limonite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.TERRACOTTA_BROWN));
    public static final DeferredBlock<Block> OCHRE_BLOCK = register("ochre_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA).mapColor(MapColor.COLOR_YELLOW));
    public static final DeferredBlock<Block> WAD_BLOCK = register("wad_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA).mapColor(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> VIVIANITE_BLOCK = register("vivianite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA).mapColor(MapColor.COLOR_BLUE));
    public static final DeferredBlock<CoalPiecesBlock> LIMONITE_PIECES =
            registerPieces("limonite_pieces", MapColor.TERRACOTTA_BROWN, ModItems.RAW_LIMONITE);
    public static final DeferredBlock<CoalyDirtBlock> OCHRE_DIRT = withItem("ochre_dirt", CoalyDirtBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).mapColor(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<CoalyGrassBlock> OCHRE_GRASS_BLOCK = withItem("ochre_grass_block",
            props -> new CoalyGrassBlock(OCHRE_DIRT, 0x9A8A3A, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK).mapColor(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<Block> QUARTZITE = register("quartzite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.QUARTZ).strength(2.0F, 6.0F));
    public static final DeferredBlock<Block> JASPILITE = register("jaspilite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_RED).strength(2.0F, 6.0F));
    public static final DeferredBlock<Block> TACONITE = register("taconite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_GRAY).strength(3.0F, 6.0F));
    public static final DeferredBlock<Block> HEMATITE_ORE = registerOre("hematite_ore", "hematite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_RED).strength(2.0F, 3.0F));
    public static final DeferredBlock<Block> MAGNETITE_ORE = registerOre("magnetite_ore", "magnetite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_BLACK).strength(3.5F, 3.0F));
    public static final DeferredBlock<Block> TIGERS_EYE_ORE = registerOre("tigers_eye_ore", "tigers_eye",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_ORANGE).strength(3.0F, 3.0F));
    public static final DeferredBlock<Block> TACONITE_SIDERITE_ORE = register("taconite_siderite_ore",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_GRAY).strength(3.5F, 3.0F));
    public static final DeferredBlock<Block> PYROLUSITE_ORE = registerOre("pyrolusite_ore", "pyrolusite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_BLACK).strength(1.5F, 3.0F));
    public static final DeferredBlock<Block> BRAUNITE_ORE = registerOre("braunite_ore", "braunite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_BLACK).strength(3.0F, 3.0F));
    public static final DeferredBlock<Block> RAW_HEMATITE_BLOCK = register("raw_hematite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.COLOR_RED));
    public static final DeferredBlock<Block> RAW_MAGNETITE_BLOCK = register("raw_magnetite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> PYROLUSITE_BLOCK = register("pyrolusite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA).mapColor(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> BRAUNITE_BLOCK = register("braunite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA).mapColor(MapColor.COLOR_BROWN));
    public static final DeferredBlock<Block> TIGERS_EYE_BLOCK = register("tigers_eye_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.EMERALD_BLOCK).mapColor(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<Block> CASSITERITE_BLOCK = register("cassiterite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).mapColor(MapColor.COLOR_BROWN));
    public static final DeferredBlock<Block> WOLFRAMITE_BLOCK = register("wolframite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).mapColor(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> ARSENOPYRITE_BLOCK = register("arsenopyrite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).mapColor(MapColor.METAL));
    public static final DeferredBlock<Block> FLUORITE_BLOCK = register("fluorite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_BLOCK).mapColor(MapColor.COLOR_PURPLE));
    public static final DeferredBlock<Block> TOPAZ_BLOCK = register("topaz_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.EMERALD_BLOCK).mapColor(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<Block> ZINNWALDITE_BLOCK = register("zinnwaldite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA).mapColor(MapColor.COLOR_BROWN));
    public static final DeferredBlock<Block> SCHEELITE_BLOCK = register("scheelite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA).mapColor(MapColor.SAND));
    public static final DeferredBlock<Block> SPHALERITE_BLOCK = register("sphalerite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.EMERALD_BLOCK).mapColor(MapColor.COLOR_ORANGE));
    public static final DeferredBlock<Block> RAW_SILVER_BLOCK = register("raw_silver_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.METAL));
    public static final DeferredBlock<Block> STIBNITE_BLOCK = register("stibnite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).mapColor(MapColor.COLOR_GRAY));
    public static final DeferredBlock<Block> GALENA_BLOCK = register("galena_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).mapColor(MapColor.COLOR_GRAY));
    public static final DeferredBlock<Block> GREISEN = register("greisen",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE).mapColor(MapColor.COLOR_LIGHT_GRAY));
    public static final DeferredBlock<Block> VEIN_QUARTZ = register("vein_quartz",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE).mapColor(MapColor.QUARTZ));
    public static final DeferredBlock<Block> SKARN = register("skarn",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE).mapColor(MapColor.TERRACOTTA_GREEN));
    public static final DeferredBlock<Block> MARBLE = register("marble",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE).mapColor(MapColor.QUARTZ).strength(1.2F, 6.0F));
    public static final DeferredBlock<Block> GREISEN_CASSITERITE_ORE =
            registerOre("greisen_cassiterite_ore", "cassiterite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> GREISEN_WOLFRAMITE_ORE =
            registerOre("greisen_wolframite_ore", "wolframite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> GREISEN_ARSENOPYRITE_ORE =
            registerOre("greisen_arsenopyrite_ore", "arsenopyrite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> GREISEN_PYRITE_ORE = registerOre("greisen_pyrite_ore", "pyrite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> GREISEN_FLUORITE_ORE = registerOre("greisen_fluorite_ore", "fluorite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> GREISEN_TOURMALINE_ORE =
            registerOre("greisen_tourmaline_ore", "tourmaline",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> GREISEN_MOLYBDENITE_ORE =
            registerOre("greisen_molybdenite_ore", "molybdenite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> GREISEN_TOPAZ_ORE = registerOre("greisen_topaz_ore", "topaz",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> GREISEN_ZINNWALDITE_ORE =
            registerOre("greisen_zinnwaldite_ore", "zinnwaldite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> VEIN_QUARTZ_CASSITERITE_ORE =
            registerOre("vein_quartz_cassiterite_ore", "cassiterite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> VEIN_QUARTZ_WOLFRAMITE_ORE =
            registerOre("vein_quartz_wolframite_ore", "wolframite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> VEIN_QUARTZ_ARSENOPYRITE_ORE =
            registerOre("vein_quartz_arsenopyrite_ore", "arsenopyrite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> VEIN_QUARTZ_FLUORITE_ORE =
            registerOre("vein_quartz_fluorite_ore", "fluorite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> VEIN_QUARTZ_TOURMALINE_ORE =
            registerOre("vein_quartz_tourmaline_ore", "tourmaline",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> SKARN_CASSITERITE_ORE = registerOre("skarn_cassiterite_ore", "cassiterite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> SKARN_SCHEELITE_ORE = registerOre("skarn_scheelite_ore", "scheelite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> SKARN_SPHALERITE_ORE = registerOre("skarn_sphalerite_ore", "sphalerite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> SKARN_CHALCOPYRITE_ORE =
            registerOre("skarn_chalcopyrite_ore", "skarn_chalcopyrite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> SKARN_MAGNETITE_ORE = registerOre("skarn_magnetite_ore", "skarn_magnetite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> MARBLE_LAPIS_ORE = registerOre("marble_lapis_ore", "lapis",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE).strength(1.2F, 6.0F));
    public static final DeferredBlock<Block> BLEACHED_ANDESITE = register("bleached_andesite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.ANDESITE).mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(1.0F, 3.0F));
    public static final DeferredBlock<Block> SINTER = register("sinter",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.SAND).strength(0.8F, 3.0F));
    public static final DeferredBlock<RedStoneOreBlock> VEIN_QUARTZ_CINNABAR_ORE = withItem(
            "vein_quartz_cinnabar_ore", RedStoneOreBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.REDSTONE_ORE).mapColor(MapColor.QUARTZ));
    public static final DeferredBlock<RedStoneOreBlock> SINTER_CINNABAR_ORE = withItem("sinter_cinnabar_ore",
            RedStoneOreBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.REDSTONE_ORE).mapColor(MapColor.SAND)
                    .strength(0.8F, 3.0F).sound(SoundType.CALCITE));
    public static final DeferredBlock<RedStoneOreBlock> BLEACHED_ANDESITE_CINNABAR_ORE = withItem(
            "bleached_andesite_cinnabar_ore", RedStoneOreBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.REDSTONE_ORE).mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(1.0F, 3.0F));
    public static final DeferredBlock<Block> VEIN_QUARTZ_STIBNITE_ORE = registerOre("vein_quartz_stibnite_ore",
            "stibnite", BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> VEIN_QUARTZ_GOLD_ORE = registerOre("vein_quartz_gold_ore", "vein_gold",
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> VEIN_QUARTZ_SILVER_ORE = registerOre("vein_quartz_silver_ore",
            "silver", BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> VEIN_QUARTZ_GALENA_ORE = registerOre("vein_quartz_galena_ore",
            "galena", BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<Block> VEIN_QUARTZ_SPHALERITE_ORE = registerOre(
            "vein_quartz_sphalerite_ore", "sphalerite", BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE));
    public static final DeferredBlock<CoalyDirtBlock> RED_EARTH = withItem("red_earth", CoalyDirtBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).mapColor(MapColor.COLOR_RED));
    public static final DeferredBlock<CoalyGrassBlock> RED_GRASS_BLOCK = withItem("red_grass_block",
            props -> new CoalyGrassBlock(RED_EARTH, 0x8F8A3E, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK).mapColor(MapColor.COLOR_RED));
    public static final DeferredBlock<Block> SERPENTINITE = register("serpentinite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_GREEN).strength(1.2F, 4.0F));
    public static final DeferredBlock<Block> MOTTLED_CLAY = register("mottled_clay",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY).mapColor(MapColor.TERRACOTTA_PINK).strength(0.8F));
    public static final DeferredBlock<Block> SAPROLITE = register("saprolite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.COARSE_DIRT).mapColor(MapColor.TERRACOTTA_WHITE)
                    .strength(0.8F).sound(SoundType.GRAVEL));
    public static final DeferredBlock<Block> SERPENTINE_SAPROLITE = register("serpentine_saprolite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.COARSE_DIRT).mapColor(MapColor.TERRACOTTA_GREEN)
                    .strength(0.8F).sound(SoundType.GRAVEL));
    public static final DeferredBlock<CoalyDirtBlock> LATERITE_DIRT = withItem("laterite_dirt",
            CoalyDirtBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.DIRT).mapColor(MapColor.TERRACOTTA_RED));
    public static final DeferredBlock<CoalyGrassBlock> LATERITE_GRASS_BLOCK = withItem("laterite_grass_block",
            props -> new CoalyGrassBlock(LATERITE_DIRT, 0x9AA548, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.GRASS_BLOCK).mapColor(MapColor.TERRACOTTA_RED));
    public static final DeferredBlock<Block> LATERITE_IRON_ORE = registerOre("laterite_iron_ore", "laterite_iron",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_RED).strength(1.5F, 4.0F));
    public static final DeferredBlock<Block> BAUXITE_ORE = registerOre("bauxite_ore", "bauxite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(1.0F, 3.0F));
    public static final DeferredBlock<Block> NICKEL_LIMONITE_ORE = registerOre("nickel_limonite_ore",
            "nickel_limonite", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_YELLOW)
                    .strength(0.8F, 3.0F).sound(SoundType.GRAVEL));
    public static final DeferredBlock<Block> ASBOLANE_ORE = registerOre("asbolane_ore", "asbolane",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_BLACK).strength(0.8F, 3.0F)
                    .sound(SoundType.GRAVEL));
    public static final DeferredBlock<Block> GARNIERITE_ORE = registerOre("garnierite_ore", "garnierite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_LIGHT_GREEN)
                    .strength(0.8F, 3.0F).sound(SoundType.GRAVEL));
    public static final DeferredBlock<Block> BAUXITE_BLOCK = register("bauxite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.TERRACOTTA).mapColor(MapColor.TERRACOTTA_ORANGE));
    public static final DeferredBlock<Block> RAW_NICKEL_LIMONITE_BLOCK = register("raw_nickel_limonite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.TERRACOTTA_YELLOW));
    public static final DeferredBlock<Block> ASBOLANE_BLOCK = register("asbolane_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_BLOCK).mapColor(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> GARNIERITE_BLOCK = register("garnierite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.EMERALD_BLOCK).mapColor(MapColor.COLOR_LIGHT_GREEN));
    public static final DeferredBlock<Block> ROCK_SALT = registerOre("rock_salt", "rock_salt",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(1.5F, 3.0F));
    public static final DeferredBlock<Block> ANHYDRITE = register("anhydrite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.CLAY).strength(1.5F, 4.0F));
    public static final DeferredBlock<Block> GYPSUM = register("gypsum",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.QUARTZ));
    public static final DeferredBlock<Block> SYLVITE_ORE = registerOre("sylvite_ore", "sylvite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_PINK).strength(1.5F, 3.0F));
    public static final DeferredBlock<Block> NATIVE_SULFUR_ORE = registerOre("native_sulfur_ore", "native_sulfur",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.COLOR_YELLOW));
    public static final DeferredBlock<Block> CALCITE_EMERALD_ORE = registerOre("calcite_emerald_ore", "emerald",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.EMERALD).strength(3.0F, 3.0F));
    public static final DeferredBlock<Block> SALT_CRUST = registerOre("salt_crust", "salt_crust",
            BlockBehaviour.Properties.ofFullCopy(Blocks.SAND).mapColor(MapColor.SNOW));
    public static final DeferredBlock<Block> LITHIUM_CRUST = registerOre("lithium_crust", "lithium_crust",
            BlockBehaviour.Properties.ofFullCopy(Blocks.SAND).mapColor(MapColor.TERRACOTTA_WHITE));
    public static final DeferredBlock<Block> NITRATINE_CRUST = registerOre("nitratine_crust", "nitratine_crust",
            BlockBehaviour.Properties.ofFullCopy(Blocks.SAND).mapColor(MapColor.SAND));
    public static final DeferredBlock<Block> SALT_BLOCK = register("salt_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.SNOW));
    public static final DeferredBlock<Block> SYLVITE_BLOCK = register("sylvite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.TERRACOTTA_PINK));
    public static final DeferredBlock<Block> SULFUR_BLOCK = register("sulfur_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.COLOR_YELLOW));
    public static final DeferredBlock<Block> LITHIUM_SALT_BLOCK = register("lithium_salt_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.TERRACOTTA_WHITE));
    public static final DeferredBlock<Block> NITRATINE_BLOCK = register("nitratine_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.SAND));
    public static final DeferredBlock<ColoredFallingBlock> HEAVY_MINERAL_SAND = withItem("heavy_mineral_sand",
            props -> new PlacerBlock(new ColorRGBA(0x2B2725), 0xFFB58AC8, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.SAND).mapColor(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> ZIRCON_BLOCK = register("zircon_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.TERRACOTTA_BROWN));
    public static final DeferredBlock<Block> MONAZITE_BLOCK = register("monazite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.TERRACOTTA_ORANGE));
    public static final DeferredBlock<Block> GABBRO = register("gabbro",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_GRAY).strength(2.5F, 8.0F));
    public static final DeferredBlock<Block> NORITE = register("norite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_LIGHT_GRAY)
                    .strength(2.5F, 8.0F));
    public static final DeferredBlock<Block> PYRRHOTITE = register("pyrrhotite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(2.0F, 6.0F));
    public static final DeferredBlock<Block> CHROMITITE = registerOre("chromitite",
            "intrusion_chromite", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_BLACK)
                    .strength(3.0F, 6.0F));
    public static final DeferredBlock<Block> PLATINUM_REEF_ORE = registerOre("platinum_reef_ore",
            "sperrylite", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_LIGHT_GRAY)
                    .strength(3.5F, 8.0F));
    public static final DeferredBlock<Block> PENTLANDITE_ORE = registerOre("pentlandite_ore",
            "pentlandite", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(2.5F, 6.0F));
    public static final DeferredBlock<Block> NORITE_PENTLANDITE_ORE = registerOre("norite_pentlandite_ore",
            "pentlandite", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_LIGHT_GRAY)
                    .strength(3.0F, 8.0F));
    public static final DeferredBlock<Block> SULFIDE_CHALCOPYRITE_ORE = registerOre("sulfide_chalcopyrite_ore",
            "intrusion_chalcopyrite", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE)
                    .mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(2.5F, 6.0F));
    public static final DeferredBlock<Block> COBALTITE_ORE = registerOre("cobaltite_ore",
            "cobaltite", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_BROWN)
                    .strength(2.5F, 6.0F));
    public static final DeferredBlock<Block> MAGNETITITE = registerOre("magnetitite",
            "titanomagnetite", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_BLACK)
                    .strength(3.0F, 6.0F));
    public static final DeferredBlock<Block> PERIDOTITE_ORICHALCUM_ORE = registerOre("peridotite_orichalcum_ore",
            "orichalcum", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_ORANGE)
                    .strength(3.5F, 9.0F));
    public static final DeferredBlock<Block> KIMBERLITE_ADAMANTITE_ORE = registerOre("kimberlite_adamantite_ore",
            "adamantite", BlockBehaviour.Properties.ofFullCopy(Blocks.DEEPSLATE).mapColor(MapColor.COLOR_GRAY)
                    .strength(4.0F, 9.0F));
    public static final DeferredBlock<Block> CAP_CARMOT_ORE = registerOre("cap_carmot_ore", "carmot",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.COLOR_MAGENTA));
    public static final DeferredBlock<Block> GYPSUM_CARMOT_ORE = registerOre("gypsum_carmot_ore", "carmot",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CALCITE).mapColor(MapColor.COLOR_MAGENTA));
    public static final DeferredBlock<Block> BANDED_QUADRILLUM_ORE = registerOre("banded_quadrillum_ore",
            "quadrillum", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_LIGHT_GRAY)
                    .strength(3.5F, 3.0F));
    public static final DeferredBlock<Block> VEIN_QUARTZ_TRUESILVER_ORE = registerOre("vein_quartz_truesilver_ore",
            "truesilver", BlockBehaviour.Properties.ofFullCopy(Blocks.GRANITE).mapColor(MapColor.QUARTZ));
    public static final DeferredBlock<Block> LAKE_AQUARIUM_ORE = registerOre("lake_aquarium_ore", "aquarium",
            BlockBehaviour.Properties.ofFullCopy(Blocks.CLAY).mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(0.8F, 1.0F).sound(SoundType.GRAVEL));
    public static final DeferredBlock<Block> CLINKER_BANGLUM_ORE = registerOre("clinker_banglum_ore", "banglum",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.TERRACOTTA_ORANGE)
                    .strength(2.0F, 5.0F));
    public static final DeferredBlock<BuddingMorkiteBlock> MORKITE_BUDDING_COAL = withItem("morkite_budding_coal",
            BuddingMorkiteBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_ORE)
                    .mapColor(MapColor.COLOR_BLACK).randomTicks().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<BuddingMorkiteBlock> MORKITE_BUDDING_ANTHRACITE =
            withItem("morkite_budding_anthracite", BuddingMorkiteBlock::new,
                    BlockBehaviour.Properties.ofFullCopy(Blocks.COAL_ORE).mapColor(MapColor.COLOR_BLACK)
                            .strength(4.0F, 4.0F).randomTicks().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<AmethystClusterBlock> SMALL_MORKITE_BUD = withItem("small_morkite_bud",
            props -> new AmethystClusterBlock(3.0F, 4.0F, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.SMALL_AMETHYST_BUD));
    public static final DeferredBlock<AmethystClusterBlock> MEDIUM_MORKITE_BUD = withItem("medium_morkite_bud",
            props -> new AmethystClusterBlock(4.0F, 3.0F, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.MEDIUM_AMETHYST_BUD));
    public static final DeferredBlock<AmethystClusterBlock> LARGE_MORKITE_BUD = withItem("large_morkite_bud",
            props -> new AmethystClusterBlock(5.0F, 3.0F, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.LARGE_AMETHYST_BUD));
    public static final DeferredBlock<AmethystClusterBlock> MORKITE_CLUSTER = withItem("morkite_cluster",
            props -> new AmethystClusterBlock(7.0F, 3.0F, props),
            BlockBehaviour.Properties.ofFullCopy(Blocks.AMETHYST_CLUSTER));
    public static final DeferredBlock<PrometheumRootSoilBlock> PROMETHEUM_ROOT_SOIL =
            withItem("prometheum_root_soil", PrometheumRootSoilBlock::new, BlockBehaviour.Properties
                    .ofFullCopy(Blocks.ROOTED_DIRT).randomTicks().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<PrometheumTuberBlock> PROMETHEUM_TUBER = BLOCKS.registerBlock(
            "prometheum_tuber", PrometheumTuberBlock::new, BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_CYAN).sound(SoundType.HANGING_ROOTS).instabreak().noCollission()
                    .noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<Block> IMPACT_BRECCIA = register("impact_breccia",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_GRAY).strength(2.5F, 6.0F));
    public static final DeferredBlock<Block> IMPACT_MELT_GLASS = register("impact_melt_glass",
            BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF).mapColor(MapColor.COLOR_BLACK).strength(1.5F, 3.0F)
                    .sound(SoundType.GLASS));
    public static final DeferredBlock<Block> METEORITE = registerOre("meteorite", "meteoric_iron",
            BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE).mapColor(MapColor.COLOR_GRAY).strength(4.0F, 6.0F));
    public static final DeferredBlock<Block> MELT_GLASS_STARRITE_ORE = registerOre("melt_glass_starrite_ore",
            "starrite", BlockBehaviour.Properties.ofFullCopy(Blocks.TUFF).mapColor(MapColor.COLOR_BLACK)
                    .strength(1.5F, 3.0F).sound(SoundType.GLASS));
    public static final DeferredBlock<Block> STREWN_STARRITE_ORE = registerOre("strewn_starrite_ore", "starrite",
            BlockBehaviour.Properties.ofFullCopy(Blocks.COARSE_DIRT).mapColor(MapColor.COLOR_BROWN));
    public static final DeferredBlock<StellariteOreBlock> STELLARITE_ORE = registerOre("stellarite_ore",
            "stellarite", StellariteOreBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_GRAY).strength(2.5F, 6.0F));
    public static final DeferredBlock<Block> METEORITE_UNOBTAINIUM_ORE = registerOre("meteorite_unobtainium_ore",
            "unobtainium", BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE).mapColor(MapColor.COLOR_GRAY)
                    .strength(4.0F, 6.0F));
    public static final DeferredBlock<Block> METEORITE_QUADRILLUM_ORE = registerOre("meteorite_quadrillum_ore",
            "quadrillum", BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE).mapColor(MapColor.COLOR_GRAY)
                    .strength(4.0F, 6.0F));
    public static final DeferredBlock<Block> BRECCIA_ADAMANTITE_ORE = registerOre("breccia_adamantite_ore",
            "adamantite", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_GRAY)
                    .strength(2.5F, 6.0F));
    public static final DeferredBlock<Block> LEY_STONE = register("ley_stone",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_PURPLE).strength(3.0F, 6.0F));
    public static final DeferredBlock<Block> LEY_RUNIC_STONE_ORE = registerOre("ley_runic_stone_ore", "runic_stone",
            BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_PURPLE).strength(3.0F, 6.0F));
    public static final DeferredBlock<Block> LEY_ARCANE_CRYSTAL_ORE = registerOre("ley_arcane_crystal_ore",
            "arcane_crystal", BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_PURPLE)
                    .strength(3.0F, 6.0F));
    public static final DeferredBlock<RuniteOreBlock> LEY_RUNITE_ORE = registerOre("ley_runite_ore", "runite",
            RuniteOreBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_ORE).mapColor(MapColor.COLOR_PURPLE)
                    .strength(4.0F, 6.0F));
    public static final DeferredBlock<DepletedRuniteBlock> DEPLETED_RUNITE_ROCK = withItem("depleted_runite_rock",
            DepletedRuniteBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE)
                    .mapColor(MapColor.COLOR_GRAY).strength(3.0F, 1200.0F).randomTicks());
    public static final DeferredBlock<LunarOreBlock> LUNAR_ORE = registerOre("lunar_ore", "lunar",
            LunarOreBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.STONE).mapColor(MapColor.COLOR_LIGHT_BLUE)
                    .strength(3.0F, 6.0F).randomTicks().lightLevel(state -> state.getValue(LunarOreBlock.LIGHT)));
    public static final DeferredBlock<VerglasCrustBlock> VERGLAS_CRUST = registerOre("verglas_crust", "verglas",
            VerglasCrustBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.BLUE_ICE)
                    .mapColor(MapColor.COLOR_LIGHT_BLUE).strength(2.0F, 3.0F));
    public static final DeferredBlock<CoalPiecesBlock> CHROMITITE_PIECES =
            registerPieces("chromitite_pieces", MapColor.COLOR_BLACK, ModItems.CHROMITE);
    public static final DeferredBlock<CoalPiecesBlock> MAGNETITITE_PIECES =
            registerPieces("magnetitite_pieces", MapColor.COLOR_BLACK, ModItems.TITANOMAGNETITE);
    public static final DeferredBlock<Block> SPERRYLITE_BLOCK = register("sperrylite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.METAL));
    public static final DeferredBlock<Block> PENTLANDITE_BLOCK = register("pentlandite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.GOLD));
    public static final DeferredBlock<Block> COBALTITE_BLOCK = register("cobaltite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.COLOR_PINK));
    public static final DeferredBlock<Block> TITANOMAGNETITE_BLOCK = register("titanomagnetite_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.COLOR_BLACK));
    public static final DeferredBlock<Block> NATIVE_PLATINUM_BLOCK = register("native_platinum_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.METAL));
    public static final DeferredBlock<Block> OSMIRIDIUM_BLOCK = register("osmiridium_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.COLOR_LIGHT_GRAY));
    public static final DeferredBlock<Block> RAW_OSMIUM_BLOCK = register("raw_osmium_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.COLOR_LIGHT_BLUE));
    public static final DeferredBlock<Block> RAW_IRIDIUM_BLOCK = register("raw_iridium_block",
            BlockBehaviour.Properties.ofFullCopy(Blocks.RAW_IRON_BLOCK).mapColor(MapColor.SNOW));
    public static final DeferredBlock<IronSheenBlock> IRON_SHEEN = BLOCKS.registerBlock("iron_sheen",
            IronSheenBlock::new, BlockBehaviour.Properties.of().mapColor(MapColor.NONE).sound(SoundType.GLASS)
                    .instabreak().noCollission().noOcclusion().pushReaction(PushReaction.DESTROY));

    public static final DeferredBlock<CrystalPressBlock> CRYSTAL_PRESS = withItem("crystal_press",
            CrystalPressBlock::new, BlockBehaviour.Properties.ofFullCopy(Blocks.BLAST_FURNACE).noOcclusion()
                    .lightLevel(state -> state.getValue(CrystalPressBlock.LIT) ? 13 : 0));
    public static final DeferredBlock<SmelterBlock> CRUCIBLE = smelter("crucible", Station.CRUCIBLE,
            MapColor.COLOR_RED, SoundType.STONE);
    public static final DeferredBlock<SmelterBlock> SHAFT_FURNACE = smelter("shaft_furnace", Station.SHAFT_FURNACE,
            MapColor.COLOR_RED, SoundType.STONE);
    public static final DeferredBlock<SmelterBlock> PHLEGETHON_FORGE = smelter("phlegethon_forge",
            Station.PHLEGETHON_FORGE, MapColor.NETHER, SoundType.NETHER_BRICKS);
    public static final DeferredBlock<TundishBlock> TUNDISH = withItem("tundish", TundishBlock::new,
            BlockBehaviour.Properties.ofFullCopy(Blocks.BRICKS).mapColor(MapColor.COLOR_BROWN)
                    .sound(SoundType.COPPER).noOcclusion());
    public static final Map<Mold, DeferredBlock<MoldBlock>> MOLDS = molds();
    public static final DeferredBlock<AnvilBlock> BRONZE_ANVIL = bronzeAnvil("bronze_anvil");
    public static final DeferredBlock<AnvilBlock> CHIPPED_BRONZE_ANVIL = bronzeAnvil("chipped_bronze_anvil");
    public static final DeferredBlock<AnvilBlock> DAMAGED_BRONZE_ANVIL = bronzeAnvil("damaged_bronze_anvil");

    public static final DeferredBlock<ColoredFallingBlock> GOLD_PLACER_GRAVEL =
            placer("gold_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFFFFD640);
    public static final DeferredBlock<ColoredFallingBlock> GOLD_PLACER_SAND =
            placer("gold_placer_sand", Blocks.SAND, SAND_DUST, 0xFFFFD640);
    public static final DeferredBlock<ColoredFallingBlock> ILMENITE_PLACER_GRAVEL =
            placer("ilmenite_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFF8CACD4);
    public static final DeferredBlock<ColoredFallingBlock> ILMENITE_PLACER_SAND =
            placer("ilmenite_placer_sand", Blocks.SAND, SAND_DUST, 0xFF8CACD4);
    public static final DeferredBlock<ColoredFallingBlock> DIAMOND_PLACER_GRAVEL =
            placer("diamond_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFF6AF0E0);
    public static final DeferredBlock<ColoredFallingBlock> DIAMOND_PLACER_SAND =
            placer("diamond_placer_sand", Blocks.SAND, SAND_DUST, 0xFF6AF0E0);
    public static final DeferredBlock<ColoredFallingBlock> MAGNETITE_PLACER_GRAVEL =
            placer("magnetite_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFFB4C0D8);
    public static final DeferredBlock<ColoredFallingBlock> MAGNETITE_PLACER_SAND =
            placer("magnetite_placer_sand", Blocks.SAND, SAND_DUST, 0xFFB4C0D8);

    public static final DeferredBlock<ColoredFallingBlock> CASSITERITE_PLACER_GRAVEL =
            placer("cassiterite_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFFE0A464);
    public static final DeferredBlock<ColoredFallingBlock> CASSITERITE_PLACER_SAND =
            placer("cassiterite_placer_sand", Blocks.SAND, SAND_DUST, 0xFFE0A464);
    public static final DeferredBlock<ColoredFallingBlock> TOPAZ_PLACER_GRAVEL =
            placer("topaz_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFFFF9A30);
    public static final DeferredBlock<ColoredFallingBlock> TOPAZ_PLACER_SAND =
            placer("topaz_placer_sand", Blocks.SAND, SAND_DUST, 0xFFFF9A30);
    public static final DeferredBlock<ColoredFallingBlock> NATIVE_PLATINUM_PLACER_GRAVEL =
            placer("native_platinum_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFFF4F4EC);
    public static final DeferredBlock<ColoredFallingBlock> NATIVE_PLATINUM_PLACER_SAND =
            placer("native_platinum_placer_sand", Blocks.SAND, SAND_DUST, 0xFFF4F4EC);
    public static final DeferredBlock<ColoredFallingBlock> OSMIRIDIUM_PLACER_GRAVEL =
            placer("osmiridium_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFFB4D0F0);
    public static final DeferredBlock<ColoredFallingBlock> OSMIRIDIUM_PLACER_SAND =
            placer("osmiridium_placer_sand", Blocks.SAND, SAND_DUST, 0xFFB4D0F0);
    public static final DeferredBlock<ColoredFallingBlock> CHROMITE_PLACER_GRAVEL =
            placer("chromite_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFFCDB8A4);
    public static final DeferredBlock<ColoredFallingBlock> CHROMITE_PLACER_SAND =
            placer("chromite_placer_sand", Blocks.SAND, SAND_DUST, 0xFFCDB8A4);
    public static final DeferredBlock<ColoredFallingBlock> WOLFRAMITE_PLACER_GRAVEL =
            placer("wolframite_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFFB4A6E4);
    public static final DeferredBlock<ColoredFallingBlock> WOLFRAMITE_PLACER_SAND =
            placer("wolframite_placer_sand", Blocks.SAND, SAND_DUST, 0xFFB4A6E4);
    public static final DeferredBlock<ColoredFallingBlock> PYROPE_PLACER_GRAVEL =
            placer("pyrope_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFFF0386E);
    public static final DeferredBlock<ColoredFallingBlock> PYROPE_PLACER_SAND =
            placer("pyrope_placer_sand", Blocks.SAND, SAND_DUST, 0xFFF0386E);
    public static final DeferredBlock<ColoredFallingBlock> CINNABAR_PLACER_GRAVEL =
            placer("cinnabar_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFFFF4A28);
    public static final DeferredBlock<ColoredFallingBlock> CINNABAR_PLACER_SAND =
            placer("cinnabar_placer_sand", Blocks.SAND, SAND_DUST, 0xFFFF4A28);
    public static final DeferredBlock<ColoredFallingBlock> ADAMANTITE_PLACER_GRAVEL =
            placer("adamantite_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFFD8E2F6);
    public static final DeferredBlock<ColoredFallingBlock> ADAMANTITE_PLACER_SAND =
            placer("adamantite_placer_sand", Blocks.SAND, SAND_DUST, 0xFFD8E2F6);
    public static final DeferredBlock<ColoredFallingBlock> TRUESILVER_PLACER_GRAVEL =
            placer("truesilver_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFFA4B8FF);
    public static final DeferredBlock<ColoredFallingBlock> TRUESILVER_PLACER_SAND =
            placer("truesilver_placer_sand", Blocks.SAND, SAND_DUST, 0xFFA4B8FF);
    public static final DeferredBlock<ColoredFallingBlock> QUADRILLUM_PLACER_GRAVEL =
            placer("quadrillum_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFF33C4AE);
    public static final DeferredBlock<ColoredFallingBlock> QUADRILLUM_PLACER_SAND =
            placer("quadrillum_placer_sand", Blocks.SAND, SAND_DUST, 0xFF33C4AE);
    public static final DeferredBlock<ColoredFallingBlock> STARRITE_PLACER_GRAVEL =
            placer("starrite_placer_gravel", Blocks.GRAVEL, GRAVEL_DUST, 0xFFF470E4);
    public static final DeferredBlock<ColoredFallingBlock> STARRITE_PLACER_SAND =
            placer("starrite_placer_sand", Blocks.SAND, SAND_DUST, 0xFFF470E4);

    public static final Map<Metal, DeferredBlock<Block>> METAL_BLOCKS = metalBlocks();

    private ModBlocks() {
    }

    /**
     * Registers one storage block per metal, built like the iron block, with its block item.
     *
     * @return the blocks by metal
     */
    private static Map<Metal, DeferredBlock<Block>> metalBlocks() {
        Map<Metal, DeferredBlock<Block>> blocks = new EnumMap<>(Metal.class);
        for (Metal metal : Metal.values()) {
            blocks.put(metal, register(metal.id() + "_block",
                    BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK)));
        }
        return blocks;
    }

    /**
     * Registers a block with a plain block item and lists the item for the creative tab.
     *
     * @param name block id
     * @param factory creates the block from its properties
     * @param properties block properties
     * @return the registered block
     */
    private static <B extends Block> DeferredBlock<B> withItem(String name,
            Function<BlockBehaviour.Properties, B> factory, BlockBehaviour.Properties properties) {
        DeferredBlock<B> block = BLOCKS.registerBlock(name, factory, properties);
        BLOCK_ITEMS.add(ITEMS.registerSimpleBlockItem(name, block));
        return block;
    }

    /**
     * Registers one wear stage of the bronze anvil with its item.
     *
     * @param name registry name
     * @return the block
     */
    private static DeferredBlock<AnvilBlock> bronzeAnvil(String name) {
        return withItem(name, AnvilBlock::new,
                BlockBehaviour.Properties.ofFullCopy(Blocks.ANVIL).mapColor(MapColor.COLOR_BROWN));
    }

    /**
     * Registers a brick smelter that glows while it burns, with its block item.
     *
     * @param name block id
     * @param station station whose recipes it runs
     * @param color colour on maps
     * @param sound sounds of the walls
     * @return the registered block
     */
    private static DeferredBlock<SmelterBlock> smelter(String name, Station station, MapColor color,
            SoundType sound) {
        return withItem(name, properties -> new SmelterBlock(station, properties),
                BlockBehaviour.Properties.ofFullCopy(Blocks.FURNACE).mapColor(color).sound(sound).noOcclusion()
                        .lightLevel(state -> state.getValue(SmelterBlock.LIT) ? 13 : 0));
    }

    /**
     * Registers the molds with their block items.
     *
     * @return block per mold
     */
    private static Map<Mold, DeferredBlock<MoldBlock>> molds() {
        Map<Mold, DeferredBlock<MoldBlock>> molds = new EnumMap<>(Mold.class);
        for (Mold mold : Mold.values()) {
            molds.put(mold, withItem(mold.name().toLowerCase(Locale.ROOT) + "_mold",
                    properties -> new MoldBlock(mold, properties),
                    BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_BLOCK).strength(3, 6).noOcclusion()
                            .forceSolidOn()));
        }
        return molds;
    }

    /**
     * Registers a placer block: gravel or sand rich in a heavy mineral, falling like its host, with its block item.
     *
     * @param name block id
     * @param host gravel or sand the placer forms in
     * @param dust colour of the falling dust particles
     * @param glitter ARGB colour of its sparks under water
     * @return the registered block
     */
    private static DeferredBlock<ColoredFallingBlock> placer(String name, Block host, ColorRGBA dust,
            int glitter) {
        return withItem(name, props -> new PlacerBlock(dust, glitter, props),
                BlockBehaviour.Properties.ofFullCopy(host));
    }

    /**
     * Registers a plain block with its block item.
     *
     * @param name block id
     * @param properties block properties
     * @return the registered block
     */
    private static DeferredBlock<Block> register(String name, BlockBehaviour.Properties properties) {
        return withItem(name, Block::new, properties);
    }

    /**
     * Registers an ore block that drops the experience of its ore data, with its block item.
     *
     * @param name block id
     * @param oreId ore id in the shipped ore data
     * @param properties block properties
     * @return the registered block
     */
    private static DeferredBlock<Block> registerOre(String name, String oreId, BlockBehaviour.Properties properties) {
        return registerOre(name, oreId, DropExperienceBlock::new, properties);
    }

    /**
     * Registers an ore block of a custom class that drops the experience of its ore data, with its block item.
     *
     * @param name block id
     * @param oreId ore id in the shipped ore data
     * @param factory creates the block from its experience range and properties
     * @param properties block properties
     * @return the registered block
     */
    private static <B extends Block> DeferredBlock<B> registerOre(String name, String oreId,
            BiFunction<UniformInt, BlockBehaviour.Properties, B> factory, BlockBehaviour.Properties properties) {
        OreDefinition ore = OreConfig.registry().ores().get(oreId);
        return withItem(name, props -> factory.apply(UniformInt.of(ore.xpMin(), ore.xpMax()), props), properties);
    }

    /**
     * Registers a bog iron ore that lets iron sheen regrow above it, with its block item.
     *
     * @param name block id
     * @param oreId ore id in the shipped ore data
     * @param properties block properties
     * @return the registered block
     */
    private static DeferredBlock<BogOreBlock> registerBogOre(String name, String oreId,
            BlockBehaviour.Properties properties) {
        OreDefinition ore = OreConfig.registry().ores().get(oreId);
        return withItem(name, props -> new BogOreBlock(UniformInt.of(ore.xpMin(), ore.xpMax()), props),
                properties.randomTicks());
    }

    /**
     * Makes a block glow like a burning seam.
     *
     * @param properties properties of the seam
     * @return the same properties, lit and emissive
     */
    private static BlockBehaviour.Properties burning(BlockBehaviour.Properties properties) {
        return properties.lightLevel(state -> 10).hasPostProcess((state, level, pos) -> true)
                .emissiveRendering((state, level, pos) -> true);
    }

    /**
     * Registers loose coal lying on the ground; it has no block item, the coal item places it.
     *
     * @param name block id
     * @param color map colour
     * @param item coal item it drops and is placed with
     * @return the registered block
     */
    private static DeferredBlock<CoalPiecesBlock> registerPieces(String name, MapColor color,
            Supplier<? extends Item> item) {
        return BLOCKS.registerBlock(name, props -> new CoalPiecesBlock(item, props),
                BlockBehaviour.Properties.of().mapColor(color).sound(SoundType.STONE).instabreak().noCollission()
                        .noOcclusion().pushReaction(PushReaction.DESTROY));
    }

    /**
     * Registers blocks, items and the creative tab entries on the mod event bus.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }

    /**
     * Gives all block items of the mod in registration order.
     *
     * @return block items for the creative tab
     */
    public static List<DeferredItem<? extends Item>> blockItems() {
        return BLOCK_ITEMS;
    }

    /**
     * Gives the blocks of loose coal.
     *
     * @return one block per coal item that can be laid down
     */
    public static List<CoalPiecesBlock> coalPieces() {
        return Stream.of(COAL_PIECES, LIGNITE_PIECES, ANTHRACITE_PIECES, LIMONITE_PIECES, CHROMITITE_PIECES,
                MAGNETITITE_PIECES).map(DeferredBlock::get).toList();
    }

    /**
     * Gives the grass blocks with a fixed tint.
     *
     * @return one grass block per coaly soil
     */
    public static List<CoalyGrassBlock> coalyGrass() {
        return Stream.of(COALY_GRASS_BLOCK, LIGNITIC_GRASS_BLOCK, OCHRE_GRASS_BLOCK, LATERITE_GRASS_BLOCK)
                .map(DeferredBlock::get)
                .toList();
    }
}
