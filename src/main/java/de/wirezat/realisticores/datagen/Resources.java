package de.wirezat.realisticores.datagen;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import java.util.List;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;

/** What the data generators know about the mod's blocks and items; a new resource is one entry here. */
final class Resources {
    private Resources() {
    }

    /** Tool tier a block needs to drop anything. */
    enum Tier {
        ANY,
        STONE,
        IRON
    }

    /** Tool that mines a block fastest. */
    enum Tool {
        PICKAXE,
        SHOVEL
    }

    /**
     * A gem or raw material with its storage block and optional armour trim material.
     *
     * @param item the item
     * @param itemTags common tags of the item without the {@code c:} namespace, such as {@code gems/peridot}
     * @param block block of nine items
     * @param storageTag name of its {@code c:storage_blocks/} tag
     * @param tier tool tier the block needs
     * @param trim armour trim material of the item, or null for none
     */
    record Resource(ItemLike item, List<String> itemTags, DeferredBlock<? extends Block> block, String storageTag,
            Tier tier, Trim trim) {
    }

    /**
     * An armour trim material.
     *
     * @param name trim material id
     * @param color colour of trim names as {@code #RRGGBB}
     * @param index item model index of the trim material
     * @param darkerOn armour materials of the same colour, on which the trim uses its darker palette
     */
    record Trim(String name, String color, float index, List<String> darkerOn) {
    }

    /**
     * An ore block that drops its mineral.
     *
     * @param block the ore block
     * @param drop item dropped without silk touch, multiplied by fortune
     * @param maxDrops most items one block drops before fortune; at least one
     * @param tags block and item tags, {@code c:} unless a namespace is given, such as {@code ores/coal}
     * @param tier tool tier the block needs
     * @param tool tool that mines it
     * @param carved true if cave carvers may cut through it
     */
    record Ore(DeferredBlock<? extends Block> block, ItemLike drop, int maxDrops, List<String> tags, Tier tier,
            Tool tool, boolean carved) {
        /**
         * Creates an ore mined with a pickaxe.
         *
         * @param block the ore block
         * @param drop item dropped without silk touch, multiplied by fortune
         * @param maxDrops most items one block drops before fortune; at least one
         * @param tags common block and item tags without the {@code c:} namespace
         * @param tier tool tier the block needs
         * @param carved true if cave carvers may cut through it
         */
        Ore(DeferredBlock<? extends Block> block, ItemLike drop, int maxDrops, List<String> tags, Tier tier,
                boolean carved) {
            this(block, drop, maxDrops, tags, tier, Tool.PICKAXE, carved);
        }
    }

    /**
     * A rock, soil or machine block.
     *
     * @param block the block
     * @param tool tool that mines it
     * @param tier tool tier it needs
     * @param carved true if cave carvers may cut through it
     */
    record Rock(DeferredBlock<? extends Block> block, Tool tool, Tier tier, boolean carved) {
    }

    /**
     * A raw material without storage block.
     *
     * @param item the item
     * @param itemTags item tags, {@code c:} unless a namespace is given, such as
     *     {@code mythicmetals:raw_materials/carmot}
     */
    record Raw(ItemLike item, List<String> itemTags) {
    }

    static final List<Resource> RESOURCES = List.of(
            new Resource(ModItems.GRAPHITE, List.of("raw_materials/graphite"), ModBlocks.GRAPHITE_BLOCK, "graphite",
                    Tier.STONE, null),
            new Resource(ModItems.NATURAL_DIAMOND, List.of("gems/diamond"), ModBlocks.NATURAL_DIAMOND_BLOCK, "diamond",
                    Tier.IRON, new Trim("natural_diamond", "#6EECD2", 0.8F, List.of("minecraft:diamond"))),
            new Resource(ModItems.BORT, List.of("gems/bort"), ModBlocks.BORT_BLOCK, "bort", Tier.IRON, null),
            new Resource(ModItems.PERIDOT, List.of("gems/peridot"), ModBlocks.PERIDOT_BLOCK, "peridot", Tier.IRON,
                    new Trim("peridot", "#6FB52F", 0.7F, List.of())),
            new Resource(ModItems.PYROPE, List.of("gems/pyrope"), ModBlocks.PYROPE_BLOCK, "pyrope", Tier.IRON,
                    new Trim("pyrope", "#C42A40", 0.4F, List.of())),
            new Resource(ModItems.CHROMITE, List.of("raw_materials/chromite"), ModBlocks.CHROMITE_BLOCK, "raw_chromite",
                    Tier.STONE, null),
            new Resource(ModItems.ILMENITE, List.of("raw_materials/ilmenite"), ModBlocks.ILMENITE_BLOCK, "raw_ilmenite",
                    Tier.STONE, null),
            new Resource(ModItems.LIGNITE, List.of("gems/lignite_coal"), ModBlocks.LIGNITE_BLOCK, "lignite_coal",
                    Tier.ANY, null),
            new Resource(ModItems.ANTHRACITE, List.of("gems/anthracite"), ModBlocks.ANTHRACITE_BLOCK, "anthracite",
                    Tier.STONE, null),
            new Resource(ModItems.RAW_URANIUM, List.of("raw_materials/uranium"), ModBlocks.RAW_URANIUM_BLOCK,
                    "raw_uranium", Tier.STONE, null),
            new Resource(ModItems.PYRITE, List.of(), ModBlocks.PYRITE_BLOCK, "pyrite", Tier.STONE,
                    new Trim("pyrite", "#BCAE55", 0.6F, List.of())),
            new Resource(ModItems.SAL_AMMONIAC, List.of(), ModBlocks.SAL_AMMONIAC_BLOCK, "sal_ammoniac", Tier.STONE,
                    null),
            new Resource(ModItems.RAW_SIDERITE, List.of("raw_materials/siderite", "raw_materials/iron"),
                    ModBlocks.RAW_SIDERITE_BLOCK, "raw_siderite", Tier.STONE, null),
            new Resource(ModItems.MALACHITE, List.of("raw_materials/malachite", "raw_materials/copper"),
                    ModBlocks.MALACHITE_BLOCK, "raw_malachite", Tier.STONE,
                    new Trim("malachite", "#2E9A62", 0.7F, List.of())),
            new Resource(ModItems.AZURITE, List.of("raw_materials/azurite", "raw_materials/copper"),
                    ModBlocks.AZURITE_BLOCK, "raw_azurite", Tier.STONE,
                    new Trim("azurite", "#2D4FB8", 0.9F, List.of())),
            new Resource(ModItems.CHALCOPYRITE, List.of("raw_materials/chalcopyrite", "raw_materials/copper"),
                    ModBlocks.CHALCOPYRITE_BLOCK, "raw_chalcopyrite", Tier.STONE, null),
            new Resource(ModItems.MOLYBDENITE, List.of("raw_materials/molybdenite"), ModBlocks.MOLYBDENITE_BLOCK,
                    "raw_molybdenite", Tier.STONE, null),
            new Resource(ModItems.CHALCOCITE, List.of("raw_materials/chalcocite", "raw_materials/copper"),
                    ModBlocks.CHALCOCITE_BLOCK, "raw_chalcocite", Tier.STONE, null),
            new Resource(ModItems.TOURMALINE, List.of("gems/tourmaline"), ModBlocks.TOURMALINE_BLOCK, "tourmaline",
                    Tier.IRON, new Trim("tourmaline", "#77828F", 0.3F, List.of())),
            new Resource(ModItems.RAW_LIMONITE, List.of("raw_materials/limonite", "raw_materials/iron"),
                    ModBlocks.RAW_LIMONITE_BLOCK, "raw_limonite", Tier.STONE, null),
            new Resource(ModItems.OCHRE, List.of("raw_materials/ochre"), ModBlocks.OCHRE_BLOCK, "ochre", Tier.ANY,
                    null),
            new Resource(ModItems.WAD, List.of("raw_materials/wad", "raw_materials/manganese"), ModBlocks.WAD_BLOCK,
                    "wad", Tier.ANY, null),
            new Resource(ModItems.VIVIANITE, List.of("raw_materials/vivianite"), ModBlocks.VIVIANITE_BLOCK,
                    "vivianite", Tier.ANY, null),
            new Resource(ModItems.RAW_HEMATITE, List.of("raw_materials/hematite", "raw_materials/iron"),
                    ModBlocks.RAW_HEMATITE_BLOCK, "raw_hematite", Tier.STONE, null),
            new Resource(ModItems.RAW_MAGNETITE, List.of("raw_materials/magnetite", "raw_materials/iron"),
                    ModBlocks.RAW_MAGNETITE_BLOCK, "raw_magnetite", Tier.STONE, null),
            new Resource(ModItems.PYROLUSITE, List.of("raw_materials/pyrolusite", "raw_materials/manganese"),
                    ModBlocks.PYROLUSITE_BLOCK, "pyrolusite", Tier.ANY, null),
            new Resource(ModItems.BRAUNITE, List.of("raw_materials/braunite", "raw_materials/manganese"),
                    ModBlocks.BRAUNITE_BLOCK, "braunite", Tier.STONE, null),
            new Resource(ModItems.TIGERS_EYE, List.of("gems/tigers_eye"), ModBlocks.TIGERS_EYE_BLOCK, "tigers_eye",
                    Tier.STONE, new Trim("tigers_eye", "#B5762A", 0.5F, List.of())),
            new Resource(ModItems.CASSITERITE, List.of("raw_materials/cassiterite", "raw_materials/tin"),
                    ModBlocks.CASSITERITE_BLOCK, "cassiterite", Tier.STONE,
                    new Trim("cassiterite", "#4C2F1B", 0.3F, List.of())),
            new Resource(ModItems.WOLFRAMITE, List.of("raw_materials/wolframite", "raw_materials/tungsten"),
                    ModBlocks.WOLFRAMITE_BLOCK, "wolframite", Tier.STONE, null),
            new Resource(ModItems.ARSENOPYRITE, List.of("raw_materials/arsenopyrite", "raw_materials/arsenic"),
                    ModBlocks.ARSENOPYRITE_BLOCK, "arsenopyrite", Tier.STONE, null),
            new Resource(ModItems.FLUORITE, List.of("gems/fluorite"), ModBlocks.FLUORITE_BLOCK, "fluorite",
                    Tier.STONE, new Trim("fluorite", "#7A40A0", 1.0F, List.of())),
            new Resource(ModItems.TOPAZ, List.of("gems/topaz"), ModBlocks.TOPAZ_BLOCK, "topaz",
                    Tier.IRON, new Trim("topaz", "#CF7D25", 0.6F, List.of())),
            new Resource(ModItems.ZINNWALDITE, List.of("raw_materials/zinnwaldite", "raw_materials/lithium"),
                    ModBlocks.ZINNWALDITE_BLOCK, "zinnwaldite", Tier.STONE, null),
            new Resource(ModItems.SCHEELITE, List.of("raw_materials/scheelite", "raw_materials/tungsten"),
                    ModBlocks.SCHEELITE_BLOCK, "scheelite", Tier.STONE, null),
            new Resource(ModItems.SPHALERITE, List.of("raw_materials/sphalerite", "raw_materials/zinc"),
                    ModBlocks.SPHALERITE_BLOCK, "sphalerite", Tier.STONE,
                    new Trim("sphalerite", "#A14512", 0.5F, List.of())),
            new Resource(ModItems.RAW_SILVER, List.of("raw_materials/silver"), ModBlocks.RAW_SILVER_BLOCK,
                    "raw_silver", Tier.STONE, new Trim("silver", "#C8D0D8", 0.2F, List.of())),
            new Resource(ModItems.STIBNITE, List.of("raw_materials/stibnite", "raw_materials/antimony"),
                    ModBlocks.STIBNITE_BLOCK, "stibnite", Tier.STONE, null),
            new Resource(ModItems.GALENA, List.of("raw_materials/galena", "raw_materials/lead"),
                    ModBlocks.GALENA_BLOCK, "galena", Tier.STONE, null),
            new Resource(ModItems.BAUXITE, List.of("raw_materials/bauxite", "raw_materials/aluminum"),
                    ModBlocks.BAUXITE_BLOCK, "bauxite", Tier.STONE, null),
            new Resource(ModItems.RAW_NICKEL_LIMONITE, List.of("raw_materials/nickel_limonite", "raw_materials/nickel"),
                    ModBlocks.RAW_NICKEL_LIMONITE_BLOCK, "raw_nickel_limonite", Tier.STONE, null),
            new Resource(ModItems.ASBOLANE, List.of("raw_materials/asbolane", "raw_materials/cobalt"),
                    ModBlocks.ASBOLANE_BLOCK, "asbolane", Tier.STONE, null),
            new Resource(ModItems.GARNIERITE, List.of("raw_materials/garnierite", "raw_materials/nickel"),
                    ModBlocks.GARNIERITE_BLOCK, "garnierite", Tier.STONE, null),
            new Resource(ModItems.SALT, List.of("dusts/salt"), ModBlocks.SALT_BLOCK, "salt", Tier.STONE, null),
            new Resource(ModItems.SYLVITE, List.of("raw_materials/sylvite"), ModBlocks.SYLVITE_BLOCK, "sylvite",
                    Tier.STONE, null),
            new Resource(ModItems.SULFUR, List.of("dusts/sulfur"), ModBlocks.SULFUR_BLOCK, "sulfur", Tier.STONE, null),
            new Resource(ModItems.LITHIUM_SALT, List.of("raw_materials/lithium"), ModBlocks.LITHIUM_SALT_BLOCK,
                    "lithium_salt", Tier.STONE, null),
            new Resource(ModItems.NITRATINE, List.of("dusts/saltpeter"), ModBlocks.NITRATINE_BLOCK, "nitratine",
                    Tier.STONE, null),
            new Resource(ModItems.ZIRCON, List.of("raw_materials/zircon"), ModBlocks.ZIRCON_BLOCK, "zircon",
                    Tier.STONE, null),
            new Resource(ModItems.MONAZITE, List.of("raw_materials/monazite"), ModBlocks.MONAZITE_BLOCK, "monazite",
                    Tier.STONE, null),
            new Resource(ModItems.SPERRYLITE, List.of("raw_materials/sperrylite", "raw_materials/platinum"),
                    ModBlocks.SPERRYLITE_BLOCK, "raw_sperrylite", Tier.STONE, null),
            new Resource(ModItems.PENTLANDITE, List.of("raw_materials/pentlandite", "raw_materials/nickel"),
                    ModBlocks.PENTLANDITE_BLOCK, "raw_pentlandite", Tier.STONE, null),
            new Resource(ModItems.COBALTITE, List.of("raw_materials/cobaltite", "raw_materials/cobalt"),
                    ModBlocks.COBALTITE_BLOCK, "raw_cobaltite", Tier.STONE, null),
            new Resource(ModItems.TITANOMAGNETITE,
                    List.of("raw_materials/titanomagnetite", "raw_materials/iron", "raw_materials/vanadium"),
                    ModBlocks.TITANOMAGNETITE_BLOCK, "raw_titanomagnetite", Tier.STONE, null),
            new Resource(ModItems.NATIVE_PLATINUM, List.of("raw_materials/platinum"),
                    ModBlocks.NATIVE_PLATINUM_BLOCK, "raw_native_platinum", Tier.STONE, null),
            new Resource(ModItems.OSMIRIDIUM, List.of("raw_materials/osmiridium"),
                    ModBlocks.OSMIRIDIUM_BLOCK, "raw_osmiridium", Tier.STONE, null),
            new Resource(ModItems.RAW_OSMIUM, List.of("raw_materials/osmium"), ModBlocks.RAW_OSMIUM_BLOCK,
                    "raw_osmium", Tier.STONE, null),
            new Resource(ModItems.RAW_IRIDIUM, List.of("raw_materials/iridium"), ModBlocks.RAW_IRIDIUM_BLOCK,
                    "raw_iridium", Tier.STONE, null));

    private static final List<String> IRONSTONE = List.of("ores/siderite", "ores/iron");
    private static final List<String> CHALCOPYRITE = List.of("ores/chalcopyrite", "ores/copper");
    private static final List<String> LIMONITE = List.of("ores/limonite", "ores/iron");
    private static final List<String> TIN = List.of("ores/cassiterite", "ores/tin");
    private static final List<String> CINNABAR = List.of("ores/cinnabar", "ores/redstone");

    static final List<Ore> ORES = List.of(
            new Ore(ModBlocks.PERIDOT_ORE, ModItems.PERIDOT, 1, List.of("ores/peridot"), Tier.STONE, true),
            new Ore(ModBlocks.KIMBERLITE_DIAMOND_ORE, ModItems.NATURAL_DIAMOND, 1, List.of("ores/diamond"), Tier.IRON,
                    true),
            new Ore(ModBlocks.KIMBERLITE_GRAPHITE_ORE, ModItems.GRAPHITE, 2, List.of("ores/graphite"), Tier.STONE,
                    true),
            new Ore(ModBlocks.KIMBERLITE_BORT_ORE, ModItems.BORT, 2, List.of("ores/bort"), Tier.STONE, true),
            new Ore(ModBlocks.COAL_SEAM, Items.COAL, 1, List.of("ores/coal"), Tier.ANY, true),
            new Ore(ModBlocks.LIGNITE_SEAM, ModItems.LIGNITE, 1, List.of("ores/lignite_coal"), Tier.ANY, true),
            new Ore(ModBlocks.ANTHRACITE_SEAM, ModItems.ANTHRACITE, 1, List.of("ores/anthracite"), Tier.STONE, true),
            new Ore(ModBlocks.BURNING_COAL_SEAM, Items.COAL, 1, List.of("ores/coal"), Tier.ANY, true),
            new Ore(ModBlocks.BURNING_LIGNITE_SEAM, ModItems.LIGNITE, 1, List.of("ores/lignite_coal"), Tier.ANY, true),
            new Ore(ModBlocks.SANDSTONE_URANIUM_ORE, ModItems.RAW_URANIUM, 1, List.of("ores/uranium"), Tier.IRON,
                    false),
            new Ore(ModBlocks.BLACK_SHALE_PYRITE_ORE, ModItems.PYRITE, 1, List.of("ores/pyrite"), Tier.STONE, false),
            new Ore(ModBlocks.SAL_AMMONIAC_CRUST, ModItems.SAL_AMMONIAC, 1, List.of("ores/sal_ammoniac"), Tier.ANY,
                    false),
            new Ore(ModBlocks.SHALE_IRONSTONE_ORE, ModItems.RAW_SIDERITE, 1, IRONSTONE, Tier.STONE, true),
            new Ore(ModBlocks.MUDSTONE_IRONSTONE_ORE, ModItems.RAW_SIDERITE, 1, IRONSTONE, Tier.STONE, true),
            new Ore(ModBlocks.BLACKBAND_IRONSTONE, ModItems.RAW_SIDERITE, 1, IRONSTONE, Tier.STONE, true),
            new Ore(ModBlocks.MALACHITE_ORE, ModItems.MALACHITE, 2, List.of("ores/malachite", "ores/copper"),
                    Tier.STONE, true),
            new Ore(ModBlocks.AZURITE_ORE, ModItems.AZURITE, 2, List.of("ores/azurite", "ores/copper"), Tier.STONE,
                    true),
            new Ore(ModBlocks.LEACHED_CHALCOPYRITE_ORE, ModItems.CHALCOPYRITE, 2, CHALCOPYRITE, Tier.STONE, true),
            new Ore(ModBlocks.POTASSIC_CHALCOPYRITE_ORE, ModItems.CHALCOPYRITE, 3, CHALCOPYRITE, Tier.STONE, true),
            new Ore(ModBlocks.PHYLLIC_CHALCOPYRITE_ORE, ModItems.CHALCOPYRITE, 3, CHALCOPYRITE, Tier.STONE, true),
            new Ore(ModBlocks.BRECCIA_CHALCOPYRITE_ORE, ModItems.CHALCOPYRITE, 4, CHALCOPYRITE, Tier.STONE, true),
            new Ore(ModBlocks.CHALCOCITE_ORE, ModItems.CHALCOCITE, 3, List.of("ores/chalcocite", "ores/copper"),
                    Tier.STONE, true),
            new Ore(ModBlocks.PHYLLIC_PYRITE_ORE, ModItems.PYRITE, 2, List.of("ores/pyrite"), Tier.STONE, true),
            new Ore(ModBlocks.MOLYBDENITE_ORE, ModItems.MOLYBDENITE, 1, List.of("ores/molybdenite"), Tier.IRON,
                    true),
            new Ore(ModBlocks.GOSSAN_GOLD_ORE, Items.GOLD_NUGGET, 6, List.of("ores/gold"), Tier.STONE, true),
            new Ore(ModBlocks.BOG_IRON_ORE, ModItems.RAW_LIMONITE, 1, LIMONITE, Tier.ANY, Tool.SHOVEL, true),
            new Ore(ModBlocks.GRASSY_BOG_IRON_ORE, ModItems.RAW_LIMONITE, 1, LIMONITE, Tier.ANY, Tool.SHOVEL, true),
            new Ore(ModBlocks.LAKE_IRON_ORE, ModItems.RAW_LIMONITE, 1, LIMONITE, Tier.ANY, Tool.SHOVEL, true),
            new Ore(ModBlocks.WAD_ORE, ModItems.WAD, 1, List.of("ores/wad", "ores/manganese"), Tier.ANY, Tool.SHOVEL,
                    true),
            new Ore(ModBlocks.CLAY_IRONSTONE_ORE, ModItems.RAW_SIDERITE, 1, IRONSTONE, Tier.ANY, Tool.SHOVEL, true),
            new Ore(ModBlocks.VIVIANITE_ORE, ModItems.VIVIANITE, 1, List.of("ores/vivianite"), Tier.ANY,
                    Tool.SHOVEL, true),
            new Ore(ModBlocks.MUD_PYRITE_ORE, ModItems.PYRITE, 1, List.of("ores/pyrite"), Tier.ANY, Tool.SHOVEL,
                    true),
            new Ore(ModBlocks.HEMATITE_ORE, ModItems.RAW_HEMATITE, 1, List.of("ores/hematite", "ores/iron"), Tier.ANY,
                    true),
            new Ore(ModBlocks.MAGNETITE_ORE, ModItems.RAW_MAGNETITE, 1, List.of("ores/magnetite", "ores/iron"),
                    Tier.STONE, true),
            new Ore(ModBlocks.TIGERS_EYE_ORE, ModItems.TIGERS_EYE, 1, List.of("ores/tigers_eye"), Tier.STONE, true),
            new Ore(ModBlocks.TACONITE_SIDERITE_ORE, ModItems.RAW_SIDERITE, 1, IRONSTONE, Tier.STONE, true),
            new Ore(ModBlocks.PYROLUSITE_ORE, ModItems.PYROLUSITE, 1, List.of("ores/pyrolusite", "ores/manganese"),
                    Tier.ANY, true),
            new Ore(ModBlocks.BRAUNITE_ORE, ModItems.BRAUNITE, 1, List.of("ores/braunite", "ores/manganese"),
                    Tier.STONE, true),
            new Ore(ModBlocks.GREISEN_CASSITERITE_ORE, ModItems.CASSITERITE, 1, TIN, Tier.STONE, true),
            new Ore(ModBlocks.GREISEN_WOLFRAMITE_ORE, ModItems.WOLFRAMITE, 1,
                    List.of("ores/wolframite", "ores/tungsten"), Tier.STONE, true),
            new Ore(ModBlocks.GREISEN_ARSENOPYRITE_ORE, ModItems.ARSENOPYRITE, 1,
                    List.of("ores/arsenopyrite", "ores/arsenic"), Tier.STONE, true),
            new Ore(ModBlocks.GREISEN_PYRITE_ORE, ModItems.PYRITE, 2, List.of("ores/pyrite"), Tier.STONE, true),
            new Ore(ModBlocks.GREISEN_FLUORITE_ORE, ModItems.FLUORITE, 2, List.of("ores/fluorite"), Tier.STONE, true),
            new Ore(ModBlocks.GREISEN_TOURMALINE_ORE, ModItems.TOURMALINE, 1, List.of("ores/tourmaline"),
                    Tier.STONE, true),
            new Ore(ModBlocks.GREISEN_MOLYBDENITE_ORE, ModItems.MOLYBDENITE, 1, List.of("ores/molybdenite"),
                    Tier.IRON, true),
            new Ore(ModBlocks.GREISEN_TOPAZ_ORE, ModItems.TOPAZ, 1, List.of("ores/topaz"), Tier.IRON, true),
            new Ore(ModBlocks.GREISEN_ZINNWALDITE_ORE, ModItems.ZINNWALDITE, 2,
                    List.of("ores/zinnwaldite", "ores/lithium"), Tier.STONE, true),
            new Ore(ModBlocks.VEIN_QUARTZ_CASSITERITE_ORE, ModItems.CASSITERITE, 2, TIN, Tier.STONE, true),
            new Ore(ModBlocks.VEIN_QUARTZ_WOLFRAMITE_ORE, ModItems.WOLFRAMITE, 1,
                    List.of("ores/wolframite", "ores/tungsten"), Tier.STONE, true),
            new Ore(ModBlocks.VEIN_QUARTZ_ARSENOPYRITE_ORE, ModItems.ARSENOPYRITE, 1,
                    List.of("ores/arsenopyrite", "ores/arsenic"), Tier.STONE, true),
            new Ore(ModBlocks.VEIN_QUARTZ_FLUORITE_ORE, ModItems.FLUORITE, 2, List.of("ores/fluorite"),
                    Tier.STONE, true),
            new Ore(ModBlocks.VEIN_QUARTZ_TOURMALINE_ORE, ModItems.TOURMALINE, 1, List.of("ores/tourmaline"),
                    Tier.STONE, true),
            new Ore(ModBlocks.SKARN_CASSITERITE_ORE, ModItems.CASSITERITE, 1, TIN, Tier.STONE, true),
            new Ore(ModBlocks.SKARN_SCHEELITE_ORE, ModItems.SCHEELITE, 1, List.of("ores/scheelite", "ores/tungsten"),
                    Tier.STONE, true),
            new Ore(ModBlocks.SKARN_SPHALERITE_ORE, ModItems.SPHALERITE, 1, List.of("ores/sphalerite", "ores/zinc"),
                    Tier.STONE, true),
            new Ore(ModBlocks.SKARN_CHALCOPYRITE_ORE, ModItems.CHALCOPYRITE, 2, List.of("ores/chalcopyrite"),
                    Tier.STONE, true),
            new Ore(ModBlocks.SKARN_MAGNETITE_ORE, ModItems.RAW_MAGNETITE, 1, List.of("ores/magnetite"),
                    Tier.STONE, true),
            new Ore(ModBlocks.MARBLE_LAPIS_ORE, Items.LAPIS_LAZULI, 9, List.of("ores/lapis"), Tier.STONE, true),
            new Ore(ModBlocks.VEIN_QUARTZ_CINNABAR_ORE, Items.REDSTONE, 5, CINNABAR, Tier.IRON, true),
            new Ore(ModBlocks.SINTER_CINNABAR_ORE, Items.REDSTONE, 5, CINNABAR, Tier.IRON, false),
            new Ore(ModBlocks.BLEACHED_ANDESITE_CINNABAR_ORE, Items.REDSTONE, 5, CINNABAR, Tier.IRON, true),
            new Ore(ModBlocks.VEIN_QUARTZ_STIBNITE_ORE, ModItems.STIBNITE, 1, List.of("ores/stibnite", "ores/antimony"),
                    Tier.IRON, true),
            new Ore(ModBlocks.VEIN_QUARTZ_GOLD_ORE, Items.RAW_GOLD, 1, List.of("ores/gold"), Tier.IRON, true),
            new Ore(ModBlocks.VEIN_QUARTZ_SILVER_ORE, ModItems.RAW_SILVER, 1, List.of("ores/silver"), Tier.STONE, true),
            new Ore(ModBlocks.VEIN_QUARTZ_GALENA_ORE, ModItems.GALENA, 2, List.of("ores/galena", "ores/lead"),
                    Tier.STONE, true),
            new Ore(ModBlocks.VEIN_QUARTZ_SPHALERITE_ORE, ModItems.SPHALERITE, 1,
                    List.of("ores/sphalerite", "ores/zinc"), Tier.STONE, true),
            new Ore(ModBlocks.LATERITE_IRON_ORE, ModItems.RAW_LIMONITE, 1, LIMONITE, Tier.ANY, true),
            new Ore(ModBlocks.BAUXITE_ORE, ModItems.BAUXITE, 1, List.of("ores/bauxite", "ores/aluminum"), Tier.ANY,
                    true),
            new Ore(ModBlocks.NICKEL_LIMONITE_ORE, ModItems.RAW_NICKEL_LIMONITE, 1, List.of("ores/nickel"), Tier.ANY,
                    true),
            new Ore(ModBlocks.ASBOLANE_ORE, ModItems.ASBOLANE, 1, List.of("ores/asbolane", "ores/cobalt"), Tier.ANY,
                    true),
            new Ore(ModBlocks.GARNIERITE_ORE, ModItems.GARNIERITE, 1, List.of("ores/garnierite", "ores/nickel"),
                    Tier.ANY, true),
            new Ore(ModBlocks.ROCK_SALT, ModItems.SALT, 4, List.of("ores/salt"), Tier.ANY, true),
            new Ore(ModBlocks.SALT_CRUST, ModItems.SALT, 2, List.of("ores/salt"), Tier.ANY, Tool.SHOVEL, true),
            new Ore(ModBlocks.SYLVITE_ORE, ModItems.SYLVITE, 1, List.of("ores/sylvite", "ores/potassiumchloride"),
                    Tier.ANY, true),
            new Ore(ModBlocks.NATIVE_SULFUR_ORE, ModItems.SULFUR, 2, List.of("ores/sulfur"), Tier.ANY, true),
            new Ore(ModBlocks.CALCITE_EMERALD_ORE, Items.EMERALD, 1, List.of("ores/emerald"), Tier.IRON, true),
            new Ore(ModBlocks.LITHIUM_CRUST, ModItems.LITHIUM_SALT, 1, List.of("ores/lithium"), Tier.ANY,
                    Tool.SHOVEL, true),
            new Ore(ModBlocks.NITRATINE_CRUST, ModItems.NITRATINE, 1, List.of("ores/saltpeter", "ores/niter"),
                    Tier.ANY, Tool.SHOVEL, true),
            new Ore(ModBlocks.CHROMITITE, ModItems.CHROMITE, 1,
                    List.of("ores/chromite", "ores/chromium"), Tier.STONE, true),
            new Ore(ModBlocks.PLATINUM_REEF_ORE, ModItems.SPERRYLITE, 1,
                    List.of("ores/platinum"), Tier.IRON, true),
            new Ore(ModBlocks.PENTLANDITE_ORE, ModItems.PENTLANDITE, 1,
                    List.of("ores/pentlandite", "ores/nickel"), Tier.STONE, true),
            new Ore(ModBlocks.NORITE_PENTLANDITE_ORE, ModItems.PENTLANDITE, 1,
                    List.of("ores/pentlandite", "ores/nickel"), Tier.STONE, true),
            new Ore(ModBlocks.SULFIDE_CHALCOPYRITE_ORE, ModItems.CHALCOPYRITE, 1,
                    List.of("ores/chalcopyrite"), Tier.STONE, true),
            new Ore(ModBlocks.COBALTITE_ORE, ModItems.COBALTITE, 1,
                    List.of("ores/cobaltite", "ores/cobalt"), Tier.STONE, true),
            new Ore(ModBlocks.MAGNETITITE, ModItems.TITANOMAGNETITE, 1,
                    List.of("ores/vanadium"), Tier.STONE, true),
            new Ore(ModBlocks.PERIDOTITE_ORICHALCUM_ORE, ModItems.RAW_ORICHALCUM, 1, fantasy("orichalcum"),
                    Tier.STONE, true),
            new Ore(ModBlocks.KIMBERLITE_ADAMANTITE_ORE, ModItems.RAW_ADAMANTITE, 1, fantasy("adamantite"),
                    Tier.IRON, true),
            new Ore(ModBlocks.CAP_CARMOT_ORE, ModItems.RAW_CARMOT, 1, fantasy("carmot"), Tier.ANY, true),
            new Ore(ModBlocks.GYPSUM_CARMOT_ORE, ModItems.RAW_CARMOT, 1, fantasy("carmot"), Tier.ANY, true),
            new Ore(ModBlocks.BANDED_QUADRILLUM_ORE, ModItems.RAW_QUADRILLUM, 1, fantasy("quadrillum"),
                    Tier.STONE, true),
            new Ore(ModBlocks.VEIN_QUARTZ_TRUESILVER_ORE, ModItems.RAW_TRUESILVER, 1,
                    List.of("ores/mythril", "mythicmetals:ores/mythril", "ores/mithril"), Tier.IRON, true),
            new Ore(ModBlocks.LAKE_AQUARIUM_ORE, ModItems.RAW_AQUARIUM, 1, fantasy("aquarium"), Tier.ANY,
                    Tool.SHOVEL, true),
            new Ore(ModBlocks.CLINKER_BANGLUM_ORE, ModItems.RAW_BANGLUM, 1, fantasy("banglum"), Tier.ANY, true),
            new Ore(ModBlocks.MORKITE_BUDDING_COAL, ModItems.MORKITE_CRYSTAL, 1, fantasy("morkite"), Tier.ANY, true),
            new Ore(ModBlocks.MORKITE_BUDDING_ANTHRACITE, ModItems.MORKITE_CRYSTAL, 1, fantasy("morkite"), Tier.STONE,
                    true),
            new Ore(ModBlocks.PROMETHEUM_ROOT_SOIL, ModItems.RAW_PROMETHEUM, 1, fantasy("prometheum"), Tier.ANY,
                    Tool.SHOVEL, false),
            new Ore(ModBlocks.METEORITE, ModItems.RAW_METEORIC_IRON, 1, List.of(), Tier.STONE, true),
            new Ore(ModBlocks.MELT_GLASS_STARRITE_ORE, ModItems.STARRITE_CRYSTAL, 1, fantasy("starrite"), Tier.IRON,
                    true),
            new Ore(ModBlocks.STREWN_STARRITE_ORE, ModItems.STARRITE_CRYSTAL, 1, fantasy("starrite"), Tier.ANY,
                    Tool.SHOVEL, false),
            new Ore(ModBlocks.STELLARITE_ORE, ModItems.STELLARITE_PIECE_RAW, 1, List.of("ores/stellarite"),
                    Tier.IRON, true),
            new Ore(ModBlocks.METEORITE_UNOBTAINIUM_ORE, ModItems.RAW_UNOBTAINIUM, 1, fantasy("unobtainium"),
                    Tier.IRON, true),
            new Ore(ModBlocks.METEORITE_QUADRILLUM_ORE, ModItems.RAW_QUADRILLUM, 1, fantasy("quadrillum"),
                    Tier.STONE, true),
            new Ore(ModBlocks.BRECCIA_ADAMANTITE_ORE, ModItems.RAW_ADAMANTITE, 1, fantasy("adamantite"), Tier.IRON,
                    true),
            new Ore(ModBlocks.LEY_RUNIC_STONE_ORE, ModItems.RUNIC_SHARD, 1, List.of("ores/runic"), Tier.IRON, true),
            new Ore(ModBlocks.LEY_ARCANE_CRYSTAL_ORE, ModItems.ARCANE_CRYSTAL_RAW, 1,
                    List.of("ores/arcane_crystal"), Tier.IRON, true),
            new Ore(ModBlocks.LEY_RUNITE_ORE, ModItems.RAW_RUNITE, 1, fantasy("runite"), Tier.IRON, true),
            new Ore(ModBlocks.LUNAR_ORE, ModItems.LUNAR_SHARD, 1, List.of(), Tier.IRON, true),
            new Ore(ModBlocks.VERGLAS_CRUST, ModItems.VERGLAS_SHARD, 1, List.of(), Tier.STONE, true));

    static final List<Raw> RAWS = List.of(
            new Raw(ModItems.RAW_ORICHALCUM, fantasy("raw_materials", "orichalcum")),
            new Raw(ModItems.RAW_ADAMANTITE, fantasy("raw_materials", "adamantite")),
            new Raw(ModItems.RAW_CARMOT, fantasy("raw_materials", "carmot")),
            new Raw(ModItems.RAW_QUADRILLUM, fantasy("raw_materials", "quadrillum")),
            new Raw(ModItems.RAW_TRUESILVER, List.of("raw_materials/mythril", "mythicmetals:raw_materials/mythril",
                    "raw_materials/mithril")),
            new Raw(ModItems.RAW_AQUARIUM, fantasy("raw_materials", "aquarium")),
            new Raw(ModItems.RAW_BANGLUM, fantasy("raw_materials", "banglum")),
            new Raw(ModItems.RAW_PROMETHEUM, fantasy("raw_materials", "prometheum")),
            new Raw(ModItems.MORKITE_CRYSTAL, List.of("mythicmetals:morkite")),
            new Raw(ModItems.RAW_METEORIC_IRON, List.of("raw_materials/iron")),
            new Raw(ModItems.STARRITE_CRYSTAL, List.of("mythicmetals:starrite")),
            new Raw(ModItems.RAW_UNOBTAINIUM, List.of("mythicmetals:unobtainium")),
            new Raw(ModItems.STELLARITE_PIECE_RAW, List.of()),
            new Raw(ModItems.RAW_RUNITE, fantasy("raw_materials", "runite")),
            new Raw(ModItems.RUNIC_SHARD, List.of()),
            new Raw(ModItems.ARCANE_CRYSTAL_RAW, List.of()),
            new Raw(ModItems.LUNAR_SHARD, List.of()),
            new Raw(ModItems.VERGLAS_SHARD, List.of()));

    static final List<Rock> ROCKS = List.of(
            new Rock(ModBlocks.KIMBERLITE, Tool.PICKAXE, Tier.STONE, true),
            new Rock(ModBlocks.KIMBERLITE_BRECCIA, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.VOLCANICLASTIC_KIMBERLITE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.WEATHERED_KIMBERLITE, Tool.SHOVEL, Tier.ANY, true),
            new Rock(ModBlocks.SERPENTINIZED_KIMBERLITE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.PERIDOTITE, Tool.PICKAXE, Tier.STONE, true),
            new Rock(ModBlocks.PYROPE_DIRT, Tool.SHOVEL, Tier.ANY, false),
            new Rock(ModBlocks.PYROPE_GRASS_BLOCK, Tool.SHOVEL, Tier.ANY, false),
            new Rock(ModBlocks.FIRECLAY, Tool.SHOVEL, Tier.ANY, true),
            new Rock(ModBlocks.SHALE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.BLACK_SHALE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.MUDSTONE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.CLINKER, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.RUST_STAINED_SHALE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.PORPHYRY, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.POTASSIC_PORPHYRY, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.PHYLLIC_ROCK, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.PROPYLITE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.GOSSAN, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.BLEACHED_PORPHYRY, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.TOURMALINE_BRECCIA, Tool.PICKAXE, Tier.STONE, true),
            new Rock(ModBlocks.COALY_DIRT, Tool.SHOVEL, Tier.ANY, false),
            new Rock(ModBlocks.LIGNITIC_DIRT, Tool.SHOVEL, Tier.ANY, false),
            new Rock(ModBlocks.COALY_GRASS_BLOCK, Tool.SHOVEL, Tier.ANY, false),
            new Rock(ModBlocks.LIGNITIC_GRASS_BLOCK, Tool.SHOVEL, Tier.ANY, false),
            new Rock(ModBlocks.OCHRE_DIRT, Tool.SHOVEL, Tier.ANY, false),
            new Rock(ModBlocks.OCHRE_GRASS_BLOCK, Tool.SHOVEL, Tier.ANY, false),
            new Rock(ModBlocks.QUARTZITE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.JASPILITE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.TACONITE, Tool.PICKAXE, Tier.STONE, true),
            new Rock(ModBlocks.RED_EARTH, Tool.SHOVEL, Tier.ANY, false),
            new Rock(ModBlocks.GREISEN, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.VEIN_QUARTZ, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.SKARN, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.MARBLE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.RED_GRASS_BLOCK, Tool.SHOVEL, Tier.ANY, false),
            new Rock(ModBlocks.CRYSTAL_PRESS, Tool.PICKAXE, Tier.STONE, false),
            new Rock(ModBlocks.BLEACHED_ANDESITE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.SINTER, Tool.PICKAXE, Tier.ANY, false),
            new Rock(ModBlocks.SERPENTINITE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.MOTTLED_CLAY, Tool.SHOVEL, Tier.ANY, true),
            new Rock(ModBlocks.SAPROLITE, Tool.SHOVEL, Tier.ANY, true),
            new Rock(ModBlocks.SERPENTINE_SAPROLITE, Tool.SHOVEL, Tier.ANY, true),
            new Rock(ModBlocks.LATERITE_DIRT, Tool.SHOVEL, Tier.ANY, false),
            new Rock(ModBlocks.LATERITE_GRASS_BLOCK, Tool.SHOVEL, Tier.ANY, false),
            new Rock(ModBlocks.ANHYDRITE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.GYPSUM, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.GABBRO, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.NORITE, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.PYRRHOTITE, Tool.PICKAXE, Tier.STONE, true),
            new Rock(ModBlocks.IMPACT_BRECCIA, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.IMPACT_MELT_GLASS, Tool.PICKAXE, Tier.ANY, true),
            new Rock(ModBlocks.LEY_STONE, Tool.PICKAXE, Tier.STONE, true),
            new Rock(ModBlocks.DEPLETED_RUNITE_ROCK, Tool.PICKAXE, Tier.ANY, false));

    /**
     * Lists blocks whose model is one texture on all sides.
     *
     * @return the plain cube blocks
     */
    static List<DeferredBlock<? extends Block>> cubes() {
        return List.of(ModBlocks.ANTHRACITE_BLOCK, ModBlocks.BORT_BLOCK, ModBlocks.CHROMITE_BLOCK,
                ModBlocks.ILMENITE_BLOCK, ModBlocks.LIGNITE_BLOCK, ModBlocks.NATURAL_DIAMOND_BLOCK,
                ModBlocks.PERIDOT_BLOCK, ModBlocks.PYRITE_BLOCK, ModBlocks.PYROPE_BLOCK,
                ModBlocks.RAW_SIDERITE_BLOCK, ModBlocks.RAW_URANIUM_BLOCK, ModBlocks.SAL_AMMONIAC_BLOCK,
                ModBlocks.MALACHITE_BLOCK, ModBlocks.AZURITE_BLOCK, ModBlocks.CHALCOPYRITE_BLOCK,
                ModBlocks.MOLYBDENITE_BLOCK, ModBlocks.CHALCOCITE_BLOCK,
                ModBlocks.TOURMALINE_BLOCK, ModBlocks.RAW_LIMONITE_BLOCK, ModBlocks.OCHRE_BLOCK, ModBlocks.WAD_BLOCK,
                ModBlocks.VIVIANITE_BLOCK, ModBlocks.RAW_HEMATITE_BLOCK, ModBlocks.RAW_MAGNETITE_BLOCK,
                ModBlocks.PYROLUSITE_BLOCK, ModBlocks.BRAUNITE_BLOCK, ModBlocks.TIGERS_EYE_BLOCK,
                ModBlocks.CASSITERITE_BLOCK, ModBlocks.WOLFRAMITE_BLOCK, ModBlocks.ARSENOPYRITE_BLOCK,
                ModBlocks.FLUORITE_BLOCK, ModBlocks.TOPAZ_BLOCK, ModBlocks.ZINNWALDITE_BLOCK, ModBlocks.SCHEELITE_BLOCK,
                ModBlocks.SPHALERITE_BLOCK, ModBlocks.RAW_SILVER_BLOCK, ModBlocks.STIBNITE_BLOCK,
                ModBlocks.GALENA_BLOCK, ModBlocks.BAUXITE_BLOCK, ModBlocks.RAW_NICKEL_LIMONITE_BLOCK,
                ModBlocks.ASBOLANE_BLOCK, ModBlocks.GARNIERITE_BLOCK, ModBlocks.SALT_BLOCK, ModBlocks.SYLVITE_BLOCK,
                ModBlocks.SULFUR_BLOCK, ModBlocks.LITHIUM_SALT_BLOCK, ModBlocks.NITRATINE_BLOCK, ModBlocks.ZIRCON_BLOCK,
                ModBlocks.MONAZITE_BLOCK, ModBlocks.SPERRYLITE_BLOCK, ModBlocks.PENTLANDITE_BLOCK,
                ModBlocks.COBALTITE_BLOCK, ModBlocks.TITANOMAGNETITE_BLOCK, ModBlocks.NATIVE_PLATINUM_BLOCK,
                ModBlocks.OSMIRIDIUM_BLOCK, ModBlocks.RAW_OSMIUM_BLOCK, ModBlocks.RAW_IRIDIUM_BLOCK,
                ModBlocks.PROMETHEUM_ROOT_SOIL);
    }

    /**
     * Names the ore tags of a Mythic Metals material.
     *
     * @param material material name such as {@code carmot}
     * @return the common and the Mythic Metals ore tag
     */
    private static List<String> fantasy(String material) {
        return fantasy("ores", material);
    }

    /**
     * Names the tags of a Mythic Metals material in one tag group.
     *
     * @param group tag group such as {@code ores} or {@code raw_materials}
     * @param material material name such as {@code carmot}
     * @return the common and the Mythic Metals tag
     */
    private static List<String> fantasy(String group, String material) {
        return List.of(group + "/" + material, "mythicmetals:" + group + "/" + material);
    }
}
