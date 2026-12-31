package de.wirezat.realisticores;

import de.wirezat.realisticores.book.FieldBookItem;
import de.wirezat.realisticores.impact.FloatingItem;
import de.wirezat.realisticores.indicator.PanItem;
import de.wirezat.realisticores.indicator.PanTiers;
import de.wirezat.realisticores.metal.Metal;
import de.wirezat.realisticores.survey.MapTargets;
import de.wirezat.realisticores.survey.TrailMapItem;
import java.util.Collection;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.world.item.FlintAndSteelItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Tiers;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registry of the mod's items. */
public final class ModItems {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(RealisticOres.MOD_ID);

    public static final DeferredItem<Item> PERIDOT = ITEMS.registerSimpleItem("peridot");
    public static final DeferredItem<Item> GRAPHITE = ITEMS.registerSimpleItem("graphite");
    public static final DeferredItem<Item> NATURAL_DIAMOND = ITEMS.registerSimpleItem("natural_diamond");
    public static final DeferredItem<Item> BORT = ITEMS.registerSimpleItem("bort");
    public static final DeferredItem<Item> PYROPE = ITEMS.registerSimpleItem("pyrope");
    public static final DeferredItem<Item> CHROMITE = ITEMS.registerSimpleItem("chromite");
    public static final DeferredItem<Item> ILMENITE = ITEMS.registerSimpleItem("ilmenite");
    public static final DeferredItem<Item> LIGNITE = ITEMS.registerSimpleItem("lignite");
    public static final DeferredItem<Item> ANTHRACITE = ITEMS.registerSimpleItem("anthracite");
    public static final DeferredItem<Item> RAW_URANIUM = ITEMS.registerSimpleItem("raw_uranium");
    public static final DeferredItem<Item> PYRITE = ITEMS.registerSimpleItem("pyrite");
    public static final DeferredItem<Item> SAL_AMMONIAC = ITEMS.registerSimpleItem("sal_ammoniac");
    public static final DeferredItem<Item> RAW_SIDERITE = ITEMS.registerSimpleItem("raw_siderite");
    public static final DeferredItem<Item> MALACHITE = ITEMS.registerSimpleItem("malachite");
    public static final DeferredItem<Item> AZURITE = ITEMS.registerSimpleItem("azurite");
    public static final DeferredItem<Item> CHALCOPYRITE = ITEMS.registerSimpleItem("chalcopyrite");
    public static final DeferredItem<Item> MOLYBDENITE = ITEMS.registerSimpleItem("molybdenite");
    public static final DeferredItem<Item> CHALCOCITE = ITEMS.registerSimpleItem("chalcocite");
    public static final DeferredItem<Item> TOURMALINE = ITEMS.registerSimpleItem("tourmaline");
    public static final DeferredItem<Item> RAW_LIMONITE = ITEMS.registerSimpleItem("raw_limonite");
    public static final DeferredItem<Item> RAW_HEMATITE = ITEMS.registerSimpleItem("raw_hematite");
    public static final DeferredItem<Item> RAW_MAGNETITE = ITEMS.registerSimpleItem("raw_magnetite");
    public static final DeferredItem<Item> PYROLUSITE = ITEMS.registerSimpleItem("pyrolusite");
    public static final DeferredItem<Item> BRAUNITE = ITEMS.registerSimpleItem("braunite");
    public static final DeferredItem<Item> TIGERS_EYE = ITEMS.registerSimpleItem("tigers_eye");
    public static final DeferredItem<Item> CASSITERITE = ITEMS.registerSimpleItem("cassiterite");
    public static final DeferredItem<Item> WOLFRAMITE = ITEMS.registerSimpleItem("wolframite");
    public static final DeferredItem<Item> ARSENOPYRITE = ITEMS.registerSimpleItem("arsenopyrite");
    public static final DeferredItem<Item> FLUORITE = ITEMS.registerSimpleItem("fluorite");
    public static final DeferredItem<Item> TOPAZ = ITEMS.registerSimpleItem("topaz");
    public static final DeferredItem<Item> ZINNWALDITE = ITEMS.registerSimpleItem("zinnwaldite");
    public static final DeferredItem<Item> SCHEELITE = ITEMS.registerSimpleItem("scheelite");
    public static final DeferredItem<Item> SPHALERITE = ITEMS.registerSimpleItem("sphalerite");
    public static final DeferredItem<Item> RAW_SILVER = ITEMS.registerSimpleItem("raw_silver");
    public static final DeferredItem<Item> STIBNITE = ITEMS.registerSimpleItem("stibnite");
    public static final DeferredItem<Item> GALENA = ITEMS.registerSimpleItem("galena");
    public static final DeferredItem<Item> BAUXITE = ITEMS.registerSimpleItem("bauxite");
    public static final DeferredItem<Item> RAW_NICKEL_LIMONITE = ITEMS.registerSimpleItem("raw_nickel_limonite");
    public static final DeferredItem<Item> ASBOLANE = ITEMS.registerSimpleItem("asbolane");
    public static final DeferredItem<Item> GARNIERITE = ITEMS.registerSimpleItem("garnierite");
    public static final DeferredItem<Item> SALT = ITEMS.registerSimpleItem("salt");
    public static final DeferredItem<Item> SYLVITE = ITEMS.registerSimpleItem("sylvite");
    public static final DeferredItem<Item> SULFUR = ITEMS.registerSimpleItem("sulfur");
    public static final DeferredItem<Item> LITHIUM_SALT = ITEMS.registerSimpleItem("lithium_salt");
    public static final DeferredItem<Item> NITRATINE = ITEMS.registerSimpleItem("nitratine");
    public static final DeferredItem<Item> ZIRCON = ITEMS.registerSimpleItem("zircon");
    public static final DeferredItem<Item> MONAZITE = ITEMS.registerSimpleItem("monazite");
    public static final DeferredItem<Item> SPERRYLITE = ITEMS.registerSimpleItem("sperrylite");
    public static final DeferredItem<Item> PENTLANDITE = ITEMS.registerSimpleItem("pentlandite");
    public static final DeferredItem<Item> COBALTITE = ITEMS.registerSimpleItem("cobaltite");
    public static final DeferredItem<Item> TITANOMAGNETITE = ITEMS.registerSimpleItem("titanomagnetite");
    public static final DeferredItem<Item> NATIVE_PLATINUM = ITEMS.registerSimpleItem("native_platinum");
    public static final DeferredItem<Item> OSMIRIDIUM = ITEMS.registerSimpleItem("osmiridium");
    public static final DeferredItem<Item> RAW_OSMIUM = ITEMS.registerSimpleItem("raw_osmium");
    public static final DeferredItem<Item> RAW_IRIDIUM = ITEMS.registerSimpleItem("raw_iridium");
    public static final DeferredItem<Item> RAW_ORICHALCUM = ITEMS.registerSimpleItem("raw_orichalcum");
    public static final DeferredItem<Item> RAW_ADAMANTITE = ITEMS.registerSimpleItem("raw_adamantite");
    public static final DeferredItem<Item> RAW_CARMOT = ITEMS.registerSimpleItem("raw_carmot");
    public static final DeferredItem<Item> RAW_QUADRILLUM = ITEMS.registerSimpleItem("raw_quadrillum");
    public static final DeferredItem<Item> RAW_TRUESILVER = ITEMS.registerSimpleItem("raw_truesilver");
    public static final DeferredItem<Item> RAW_AQUARIUM = ITEMS.registerSimpleItem("raw_aquarium");
    public static final DeferredItem<Item> RAW_BANGLUM = ITEMS.registerSimpleItem("raw_banglum");
    public static final DeferredItem<Item> MORKITE_CRYSTAL = ITEMS.registerSimpleItem("morkite_crystal");
    public static final DeferredItem<Item> RAW_PROMETHEUM = ITEMS.registerSimpleItem("raw_prometheum");
    public static final DeferredItem<Item> RAW_METEORIC_IRON = ITEMS.registerSimpleItem("raw_meteoric_iron");
    public static final DeferredItem<Item> STARRITE_CRYSTAL = ITEMS.registerSimpleItem("starrite_crystal");
    public static final DeferredItem<Item> RAW_UNOBTAINIUM = ITEMS.registerItem("raw_unobtainium", FloatingItem::new);
    public static final DeferredItem<Item> UNOBTAINIUM = ITEMS.registerItem("unobtainium", FloatingItem::new);
    public static final DeferredItem<Item> STELLARITE_PIECE_RAW = ITEMS.registerSimpleItem("stellarite_piece_raw");
    public static final DeferredItem<Item> RAW_RUNITE = ITEMS.registerSimpleItem("raw_runite");
    public static final DeferredItem<Item> RUNIC_SHARD = ITEMS.registerSimpleItem("runic_shard");
    public static final DeferredItem<Item> ARCANE_CRYSTAL_RAW = ITEMS.registerSimpleItem("arcane_crystal_raw");
    public static final DeferredItem<Item> LUNAR_SHARD = ITEMS.registerSimpleItem("lunar_shard");
    public static final DeferredItem<Item> VERGLAS_SHARD = ITEMS.registerSimpleItem("verglas_shard");
    public static final DeferredItem<Item> OCHRE = ITEMS.registerSimpleItem("ochre");
    public static final DeferredItem<Item> WAD = ITEMS.registerSimpleItem("wad");
    public static final DeferredItem<Item> VIVIANITE = ITEMS.registerSimpleItem("vivianite");
    public static final DeferredItem<Item> PYRITE_STRIKER = ITEMS.register("pyrite_striker",
            () -> new FlintAndSteelItem(new Item.Properties().durability(16)));
    public static final DeferredItem<FieldBookItem> FIELD_BOOK = ITEMS.registerItem("field_book", FieldBookItem::new,
            new Item.Properties().stacksTo(1));
    public static final DeferredItem<TrailMapItem> KIMBERLITE_MAP = map("kimberlite_map",
            () -> MapTargets.KIMBERLITE, false);
    public static final DeferredItem<TrailMapItem> PORPHYRY_MAP = map("porphyry_map", () -> MapTargets.PORPHYRY, false);
    public static final DeferredItem<TrailMapItem> IRON_FORMATION_MAP = map("iron_formation_map",
            () -> MapTargets.IRON_FORMATION, false);
    public static final DeferredItem<TrailMapItem> GRANITE_GREISEN_MAP = map("granite_greisen_map",
            () -> MapTargets.GREISEN, false);
    public static final DeferredItem<TrailMapItem> OPHIOLITE_MAP = map("ophiolite_map",
            () -> MapTargets.OPHIOLITE, false);
    public static final DeferredItem<TrailMapItem> MAFIC_INTRUSION_MAP = map("mafic_intrusion_map",
            () -> MapTargets.MAFIC_INTRUSION, false);
    public static final DeferredItem<TrailMapItem> IMPACT_CRATER_MAP = map("impact_crater_map",
            () -> MapTargets.IMPACT_CRATER, false);
    public static final DeferredItem<TrailMapItem> ORE_VEINS_MAP = map("ore_veins_map",
            () -> MapTargets.ORE_VEINS, false);
    public static final DeferredItem<TrailMapItem> BEACH_PLACER_MAP = map("beach_placer_map",
            () -> MapTargets.BEACH_PLACER, true);
    public static final DeferredItem<TrailMapItem> COAL_BASIN_MAP = map("coal_basin_map",
            () -> MapTargets.COAL_BASIN, true);
    public static final DeferredItem<TrailMapItem> EVAPORITE_BASIN_MAP = map("evaporite_basin_map",
            () -> MapTargets.EVAPORITE_BASIN, true);
    public static final DeferredItem<TrailMapItem> LATERITE_MAP = map("laterite_map", () -> MapTargets.LATERITE, true);
    public static final DeferredItem<TrailMapItem> LEY_LINE_MAP = map("ley_line_map", () -> MapTargets.LEY_LINE, true);
    public static final DeferredItem<TrailMapItem> SALT_PAN_MAP = map("salt_pan_map", () -> MapTargets.SALT_PAN, true);
    public static final DeferredItem<PanItem> WOODEN_PAN = ITEMS.register("wooden_pan",
            () -> new PanItem(Tiers.WOOD, new Item.Properties()));
    public static final DeferredItem<PanItem> STONE_PAN = ITEMS.register("stone_pan",
            () -> new PanItem(Tiers.STONE, new Item.Properties()));
    public static final DeferredItem<PanItem> BRONZE_PAN = ITEMS.register("bronze_pan",
            () -> new PanItem(PanTiers.BRONZE, new Item.Properties()));
    public static final DeferredItem<PanItem> IRON_PAN = ITEMS.register("iron_pan",
            () -> new PanItem(Tiers.IRON, new Item.Properties()));
    public static final DeferredItem<PanItem> STEEL_PAN = ITEMS.register("steel_pan",
            () -> new PanItem(PanTiers.STEEL, new Item.Properties()));
    public static final DeferredItem<PanItem> GOLDEN_PAN = ITEMS.register("golden_pan",
            () -> new PanItem(Tiers.GOLD, new Item.Properties()));
    public static final DeferredItem<PanItem> DIAMOND_PAN = ITEMS.register("diamond_pan",
            () -> new PanItem(Tiers.DIAMOND, new Item.Properties()));
    public static final DeferredItem<PanItem> NETHERITE_PAN = ITEMS.register("netherite_pan",
            () -> new PanItem(Tiers.NETHERITE, new Item.Properties().fireResistant()));
    public static final List<DeferredItem<PanItem>> PANS = List.of(WOODEN_PAN, STONE_PAN, BRONZE_PAN, IRON_PAN,
            STEEL_PAN, GOLDEN_PAN, DIAMOND_PAN, NETHERITE_PAN);
    public static final DeferredItem<Item> SLAG = ITEMS.registerSimpleItem("slag");
    public static final DeferredItem<Item> IRON_BLOOM = ITEMS.registerSimpleItem("iron_bloom");
    public static final DeferredItem<Item> ROASTED_CHALCOCITE = ITEMS.registerSimpleItem("roasted_chalcocite");
    public static final DeferredItem<Item> ROASTED_CHALCOPYRITE = ITEMS.registerSimpleItem("roasted_chalcopyrite");
    public static final DeferredItem<Item> ROASTED_LIMONITE = ITEMS.registerSimpleItem("roasted_limonite");
    public static final DeferredItem<Item> ROASTED_SIDERITE = ITEMS.registerSimpleItem("roasted_siderite");
    public static final DeferredItem<Item> ROASTED_GALENA = ITEMS.registerSimpleItem("roasted_galena");
    public static final DeferredItem<Item> ROASTED_SPHALERITE = ITEMS.registerSimpleItem("roasted_sphalerite");
    public static final DeferredItem<Item> ROASTED_PENTLANDITE = ITEMS.registerSimpleItem("roasted_pentlandite");
    public static final DeferredItem<Item> ROASTED_COBALTITE = ITEMS.registerSimpleItem("roasted_cobaltite");
    public static final DeferredItem<Item> COPPER_NUGGET = ITEMS.registerSimpleItem("copper_nugget");
    public static final Map<Metal, DeferredItem<Item>> METAL_INGOTS = metalItems(Metal::ingotId);
    public static final Map<Metal, DeferredItem<Item>> METAL_NUGGETS = metalItems(Metal::nuggetId);

    private ModItems() {
    }

    /**
     * Registers an empty survey map.
     *
     * @param id item id
     * @param target gives the finder of the marked point
     * @param ring true to draw a ring around the point, false to draw a cross on it
     * @return the item
     */
    private static DeferredItem<TrailMapItem> map(String id, Supplier<TrailMapItem.Target> target, boolean ring) {
        return ITEMS.register(id, () -> new TrailMapItem(new Item.Properties().stacksTo(1), target.get(), ring));
    }

    /**
     * Registers one plain item per metal.
     *
     * @param itemId item id of a metal, such as {@link Metal#ingotId()}
     * @return the items by metal
     */
    private static Map<Metal, DeferredItem<Item>> metalItems(Function<Metal, String> itemId) {
        Map<Metal, DeferredItem<Item>> items = new EnumMap<>(Metal.class);
        for (Metal metal : Metal.values()) {
            items.put(metal, ITEMS.registerSimpleItem(itemId.apply(metal)));
        }
        return items;
    }

    /**
     * Registers the items and their creative tab entries on the mod event bus.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }

    /**
     * Gives all plain items of the mod in registration order.
     *
     * @return items for the creative tab
     */
    public static Collection<DeferredHolder<Item, ? extends Item>> items() {
        return ITEMS.getEntries();
    }
}
