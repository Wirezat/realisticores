package de.wirezat.realisticores;

import de.dafuqs.fractal.api.CreativeSubTab;
import de.dafuqs.fractal.interfaces.ICreativeTabParent;
import de.wirezat.realisticores.indicator.PanEnchantments;
import de.wirezat.realisticores.metal.Metal;
import de.wirezat.realisticores.survey.SurveyMaps;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.EnchantedBookItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentInstance;
import net.minecraft.world.level.ItemLike;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Registry of the mod's creative tab and its subtabs, one per section. */
public final class ModTabs {
    private static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, RealisticOres.MOD_ID);
    static final List<String> SECTIONS = List.of("prospecting", "smelting", "metals", "kimberlite", "coal",
            "porphyry", "bog_iron", "iron_formation", "granite_greisen", "ore_veins", "laterite", "mafic_intrusion",
            "evaporite", "beach_placer", "impact_crater", "ley_line", "fantasy");

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAIN = TABS.register("main",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup." + RealisticOres.MOD_ID))
                    .icon(() -> new ItemStack(ModItems.NATURAL_DIAMOND.get()))
                    .displayItems((parameters, output) -> {
                        for (CreativeSubTab child : ((ICreativeTabParent) ModTabs.MAIN.get()).fractal$getChildren()) {
                            child.buildContents(parameters);
                            output.acceptAll(child.getDisplayItems());
                        }
                    })
                    .build());

    private ModTabs() {
    }

    /**
     * Adds one Fractal subtab per section to the main tab.
     */
    public static void registerSubTabs() {
        for (String key : SECTIONS) {
            new CreativeSubTab.Builder(MAIN.get(), ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, key),
                    Component.translatable("itemGroup." + RealisticOres.MOD_ID + "." + key))
                    .entries((parameters, output) -> {
                        Set<Item> missing = missingFantasyItems();
                        output.acceptAll(sections(parameters.holders()).get(key).stream()
                                .filter(stack -> !missing.contains(stack.getItem())).toList());
                    })
                    .build();
        }
    }

    /**
     * Lists the items of each section: prospecting tools, smelters, anvil and their products, metals, then one section
     * per deposit with rocks, ores, resources and storage blocks.
     *
     * @param holders registry lookup for the enchanted books
     * @return items per section key, in tab order
     */
    static Map<String, List<ItemStack>> sections(HolderLookup.Provider holders) {
        Map<String, List<ItemStack>> sections = new LinkedHashMap<>();
        List<ItemStack> prospecting = new ArrayList<>(stacks(ModItems.FIELD_BOOK));
        prospecting.addAll(stacks(ModItems.PANS.toArray(ItemLike[]::new)));
        SurveyMaps.ALL.forEach(map -> prospecting.add(map.item().toStack()));
        prospecting.addAll(stacks(ModBlocks.CRYSTAL_PRESS));
        prospecting.addAll(trailSenseBooks(holders));
        sections.put("prospecting", prospecting);
        sections.put("smelting", stacks(ModBlocks.CRUCIBLE, ModBlocks.SHAFT_FURNACE, ModBlocks.BRONZE_ANVIL,
                ModBlocks.CHIPPED_BRONZE_ANVIL, ModBlocks.DAMAGED_BRONZE_ANVIL,
                ModItems.ROASTED_CHALCOCITE, ModItems.ROASTED_CHALCOPYRITE,
                ModItems.ROASTED_LIMONITE, ModItems.ROASTED_SIDERITE, ModItems.ROASTED_GALENA,
                ModItems.ROASTED_SPHALERITE, ModItems.ROASTED_PENTLANDITE, ModItems.ROASTED_COBALTITE,
                ModItems.IRON_BLOOM, ModItems.SLAG));
        List<ItemStack> metals = new ArrayList<>(stacks(ModItems.COPPER_NUGGET));
        for (Metal metal : Metal.values()) {
            metals.addAll(stacks(metal.ingot(), metal.nugget(), metal.block()));
        }
        sections.put("metals", metals);
        sections.put("kimberlite", stacks(ModBlocks.KIMBERLITE, ModBlocks.KIMBERLITE_BRECCIA,
                ModBlocks.VOLCANICLASTIC_KIMBERLITE, ModBlocks.WEATHERED_KIMBERLITE, ModBlocks.SERPENTINIZED_KIMBERLITE,
                ModBlocks.PERIDOTITE, ModBlocks.PYROPE_DIRT, ModBlocks.PYROPE_GRASS_BLOCK,
                ModBlocks.KIMBERLITE_DIAMOND_ORE, ModBlocks.KIMBERLITE_BORT_ORE,
                ModBlocks.KIMBERLITE_GRAPHITE_ORE, ModBlocks.PERIDOT_ORE, ModItems.NATURAL_DIAMOND, ModItems.BORT,
                ModItems.GRAPHITE, ModItems.PERIDOT, ModItems.PYROPE, ModItems.CHROMITE, ModItems.ILMENITE,
                ModBlocks.NATURAL_DIAMOND_BLOCK, ModBlocks.BORT_BLOCK, ModBlocks.GRAPHITE_BLOCK,
                ModBlocks.PERIDOT_BLOCK, ModBlocks.PYROPE_BLOCK, ModBlocks.CHROMITE_BLOCK, ModBlocks.ILMENITE_BLOCK,
                ModBlocks.DIAMOND_PLACER_GRAVEL, ModBlocks.DIAMOND_PLACER_SAND, ModBlocks.ILMENITE_PLACER_GRAVEL,
                ModBlocks.ILMENITE_PLACER_SAND,
                ModBlocks.PYROPE_PLACER_GRAVEL, ModBlocks.PYROPE_PLACER_SAND,
                ModBlocks.CHROMITE_PLACER_GRAVEL, ModBlocks.CHROMITE_PLACER_SAND));
        sections.put("coal", stacks(ModBlocks.SHALE, ModBlocks.BLACK_SHALE, ModBlocks.MUDSTONE, ModBlocks.FIRECLAY,
                ModBlocks.CLINKER, ModBlocks.RUST_STAINED_SHALE, ModBlocks.COALY_DIRT, ModBlocks.COALY_GRASS_BLOCK,
                ModBlocks.LIGNITIC_DIRT, ModBlocks.LIGNITIC_GRASS_BLOCK, ModBlocks.COAL_SEAM, ModBlocks.LIGNITE_SEAM,
                ModBlocks.ANTHRACITE_SEAM, ModBlocks.BURNING_COAL_SEAM, ModBlocks.BURNING_LIGNITE_SEAM,
                ModBlocks.SHALE_IRONSTONE_ORE, ModBlocks.MUDSTONE_IRONSTONE_ORE, ModBlocks.BLACKBAND_IRONSTONE,
                ModBlocks.SANDSTONE_URANIUM_ORE, ModBlocks.BLACK_SHALE_PYRITE_ORE, ModBlocks.SAL_AMMONIAC_CRUST,
                ModItems.LIGNITE, ModItems.ANTHRACITE, ModItems.RAW_SIDERITE, ModItems.RAW_URANIUM, ModItems.PYRITE,
                ModItems.SAL_AMMONIAC, ModBlocks.LIGNITE_BLOCK, ModBlocks.ANTHRACITE_BLOCK,
                ModBlocks.RAW_SIDERITE_BLOCK, ModBlocks.RAW_URANIUM_BLOCK, ModBlocks.PYRITE_BLOCK,
                ModBlocks.SAL_AMMONIAC_BLOCK));
        sections.put("porphyry", stacks(ModBlocks.PORPHYRY, ModBlocks.POTASSIC_PORPHYRY, ModBlocks.PHYLLIC_ROCK,
                ModBlocks.PROPYLITE, ModBlocks.BLEACHED_PORPHYRY, ModBlocks.GOSSAN, ModBlocks.TOURMALINE_BRECCIA,
                ModBlocks.POTASSIC_CHALCOPYRITE_ORE, ModBlocks.PHYLLIC_CHALCOPYRITE_ORE,
                ModBlocks.BRECCIA_CHALCOPYRITE_ORE, ModBlocks.LEACHED_CHALCOPYRITE_ORE, ModBlocks.PHYLLIC_PYRITE_ORE,
                ModBlocks.MOLYBDENITE_ORE, ModBlocks.CHALCOCITE_ORE, ModBlocks.MALACHITE_ORE, ModBlocks.AZURITE_ORE,
                ModBlocks.GOSSAN_GOLD_ORE, ModItems.CHALCOPYRITE, ModItems.CHALCOCITE, ModItems.MALACHITE,
                ModItems.AZURITE, ModItems.MOLYBDENITE, ModItems.TOURMALINE, ModBlocks.CHALCOPYRITE_BLOCK,
                ModBlocks.CHALCOCITE_BLOCK, ModBlocks.MALACHITE_BLOCK, ModBlocks.AZURITE_BLOCK,
                ModBlocks.MOLYBDENITE_BLOCK, ModBlocks.TOURMALINE_BLOCK, ModBlocks.GOLD_PLACER_GRAVEL,
                ModBlocks.GOLD_PLACER_SAND));
        sections.put("bog_iron", stacks(ModBlocks.OCHRE_DIRT, ModBlocks.OCHRE_GRASS_BLOCK, ModBlocks.BOG_IRON_ORE,
                ModBlocks.GRASSY_BOG_IRON_ORE, ModBlocks.LAKE_IRON_ORE, ModBlocks.WAD_ORE, ModBlocks.CLAY_IRONSTONE_ORE,
                ModBlocks.VIVIANITE_ORE, ModBlocks.MUD_PYRITE_ORE, ModItems.RAW_LIMONITE, ModItems.OCHRE, ModItems.WAD,
                ModItems.VIVIANITE, ModBlocks.RAW_LIMONITE_BLOCK, ModBlocks.OCHRE_BLOCK, ModBlocks.WAD_BLOCK,
                ModBlocks.VIVIANITE_BLOCK, ModItems.PYRITE_STRIKER));
        sections.put("iron_formation", stacks(ModBlocks.QUARTZITE, ModBlocks.JASPILITE, ModBlocks.TACONITE,
                ModBlocks.RED_EARTH, ModBlocks.RED_GRASS_BLOCK, ModBlocks.HEMATITE_ORE, ModBlocks.TIGERS_EYE_ORE,
                ModBlocks.MAGNETITE_ORE, ModBlocks.TACONITE_SIDERITE_ORE, ModBlocks.PYROLUSITE_ORE,
                ModBlocks.BRAUNITE_ORE, ModItems.RAW_HEMATITE, ModItems.RAW_MAGNETITE, ModItems.PYROLUSITE,
                ModItems.BRAUNITE, ModItems.TIGERS_EYE, ModBlocks.RAW_HEMATITE_BLOCK, ModBlocks.RAW_MAGNETITE_BLOCK,
                ModBlocks.PYROLUSITE_BLOCK, ModBlocks.BRAUNITE_BLOCK, ModBlocks.TIGERS_EYE_BLOCK,
                ModBlocks.MAGNETITE_PLACER_GRAVEL, ModBlocks.MAGNETITE_PLACER_SAND));
        sections.put("granite_greisen", stacks(
                ModBlocks.GREISEN, ModBlocks.VEIN_QUARTZ, ModBlocks.SKARN, ModBlocks.MARBLE,
                ModBlocks.GREISEN_CASSITERITE_ORE, ModBlocks.GREISEN_WOLFRAMITE_ORE,
                ModBlocks.GREISEN_ARSENOPYRITE_ORE, ModBlocks.GREISEN_PYRITE_ORE, ModBlocks.GREISEN_FLUORITE_ORE,
                ModBlocks.GREISEN_TOURMALINE_ORE, ModBlocks.GREISEN_MOLYBDENITE_ORE, ModBlocks.GREISEN_TOPAZ_ORE,
                ModBlocks.GREISEN_ZINNWALDITE_ORE, ModBlocks.VEIN_QUARTZ_CASSITERITE_ORE,
                ModBlocks.VEIN_QUARTZ_WOLFRAMITE_ORE, ModBlocks.VEIN_QUARTZ_ARSENOPYRITE_ORE,
                ModBlocks.VEIN_QUARTZ_FLUORITE_ORE, ModBlocks.VEIN_QUARTZ_TOURMALINE_ORE,
                ModBlocks.SKARN_CASSITERITE_ORE, ModBlocks.SKARN_SCHEELITE_ORE, ModBlocks.SKARN_SPHALERITE_ORE,
                ModBlocks.SKARN_CHALCOPYRITE_ORE, ModBlocks.SKARN_MAGNETITE_ORE, ModBlocks.MARBLE_LAPIS_ORE,
                ModItems.CASSITERITE, ModItems.WOLFRAMITE, ModItems.ARSENOPYRITE,
                ModItems.FLUORITE, ModItems.TOPAZ, ModItems.ZINNWALDITE, ModItems.SCHEELITE, ModItems.SPHALERITE,
                ModBlocks.CASSITERITE_BLOCK, ModBlocks.WOLFRAMITE_BLOCK, ModBlocks.ARSENOPYRITE_BLOCK,
                ModBlocks.FLUORITE_BLOCK, ModBlocks.TOPAZ_BLOCK, ModBlocks.ZINNWALDITE_BLOCK, ModBlocks.SCHEELITE_BLOCK,
                ModBlocks.SPHALERITE_BLOCK, ModBlocks.CASSITERITE_PLACER_GRAVEL, ModBlocks.CASSITERITE_PLACER_SAND,
                ModBlocks.TOPAZ_PLACER_GRAVEL, ModBlocks.TOPAZ_PLACER_SAND,
                ModBlocks.WOLFRAMITE_PLACER_GRAVEL, ModBlocks.WOLFRAMITE_PLACER_SAND));
        sections.put("ore_veins", stacks(ModBlocks.BLEACHED_ANDESITE, ModBlocks.SINTER,
                ModBlocks.VEIN_QUARTZ_CINNABAR_ORE, ModBlocks.SINTER_CINNABAR_ORE,
                ModBlocks.BLEACHED_ANDESITE_CINNABAR_ORE, ModBlocks.VEIN_QUARTZ_STIBNITE_ORE,
                ModBlocks.VEIN_QUARTZ_GOLD_ORE, ModBlocks.VEIN_QUARTZ_SILVER_ORE, ModBlocks.VEIN_QUARTZ_GALENA_ORE,
                ModBlocks.VEIN_QUARTZ_SPHALERITE_ORE, ModItems.RAW_SILVER, ModItems.STIBNITE, ModItems.GALENA,
                ModBlocks.RAW_SILVER_BLOCK, ModBlocks.STIBNITE_BLOCK, ModBlocks.GALENA_BLOCK,
                ModBlocks.CINNABAR_PLACER_GRAVEL, ModBlocks.CINNABAR_PLACER_SAND));
        sections.put("laterite", stacks(ModBlocks.LATERITE_DIRT, ModBlocks.LATERITE_GRASS_BLOCK,
                ModBlocks.MOTTLED_CLAY, ModBlocks.SAPROLITE, ModBlocks.SERPENTINE_SAPROLITE, ModBlocks.SERPENTINITE,
                ModBlocks.LATERITE_IRON_ORE, ModBlocks.BAUXITE_ORE, ModBlocks.NICKEL_LIMONITE_ORE,
                ModBlocks.ASBOLANE_ORE, ModBlocks.GARNIERITE_ORE, ModItems.BAUXITE, ModItems.RAW_NICKEL_LIMONITE,
                ModItems.ASBOLANE, ModItems.GARNIERITE, ModBlocks.BAUXITE_BLOCK, ModBlocks.RAW_NICKEL_LIMONITE_BLOCK,
                ModBlocks.ASBOLANE_BLOCK, ModBlocks.GARNIERITE_BLOCK));
        sections.put("mafic_intrusion", stacks(ModBlocks.GABBRO, ModBlocks.NORITE, ModBlocks.PYRRHOTITE,
                ModBlocks.CHROMITITE, ModBlocks.PLATINUM_REEF_ORE, ModBlocks.PENTLANDITE_ORE,
                ModBlocks.NORITE_PENTLANDITE_ORE, ModBlocks.SULFIDE_CHALCOPYRITE_ORE, ModBlocks.COBALTITE_ORE,
                ModBlocks.MAGNETITITE, ModItems.SPERRYLITE, ModItems.PENTLANDITE, ModItems.COBALTITE,
                ModItems.TITANOMAGNETITE, ModItems.NATIVE_PLATINUM, ModItems.OSMIRIDIUM, ModBlocks.SPERRYLITE_BLOCK,
                ModBlocks.PENTLANDITE_BLOCK, ModBlocks.COBALTITE_BLOCK, ModBlocks.TITANOMAGNETITE_BLOCK,
                ModBlocks.NATIVE_PLATINUM_BLOCK, ModBlocks.OSMIRIDIUM_BLOCK, ModItems.RAW_OSMIUM,
                ModItems.RAW_IRIDIUM, ModBlocks.RAW_OSMIUM_BLOCK, ModBlocks.RAW_IRIDIUM_BLOCK,
                ModBlocks.NATIVE_PLATINUM_PLACER_GRAVEL, ModBlocks.NATIVE_PLATINUM_PLACER_SAND,
                ModBlocks.OSMIRIDIUM_PLACER_GRAVEL, ModBlocks.OSMIRIDIUM_PLACER_SAND));
        sections.put("evaporite", stacks(ModBlocks.ANHYDRITE, ModBlocks.GYPSUM, ModBlocks.ROCK_SALT,
                ModBlocks.SYLVITE_ORE, ModBlocks.NATIVE_SULFUR_ORE, ModBlocks.CALCITE_EMERALD_ORE, ModBlocks.SALT_CRUST,
                ModBlocks.LITHIUM_CRUST, ModBlocks.NITRATINE_CRUST, ModItems.SALT, ModItems.SYLVITE, ModItems.SULFUR,
                ModItems.LITHIUM_SALT, ModItems.NITRATINE, ModBlocks.SALT_BLOCK, ModBlocks.SYLVITE_BLOCK,
                ModBlocks.SULFUR_BLOCK, ModBlocks.LITHIUM_SALT_BLOCK, ModBlocks.NITRATINE_BLOCK));
        sections.put("beach_placer", stacks(ModBlocks.HEAVY_MINERAL_SAND, ModItems.ZIRCON, ModItems.MONAZITE,
                ModBlocks.ZIRCON_BLOCK, ModBlocks.MONAZITE_BLOCK));
        sections.put("impact_crater", stacks(ModBlocks.IMPACT_BRECCIA, ModBlocks.IMPACT_MELT_GLASS,
                ModBlocks.METEORITE, ModItems.RAW_METEORIC_IRON));
        sections.put("ley_line", stacks(ModBlocks.LEY_STONE, ModBlocks.DEPLETED_RUNITE_ROCK));
        sections.put("fantasy", fantasyItems().values().stream().flatMap(List::stream).map(ItemStack::new).toList());
        return sections;
    }

    /**
     * Lists the items of each fantasy ore.
     *
     * @return ore blocks and raw item by ore id, in tab order
     */
    private static Map<String, List<ItemLike>> fantasyItems() {
        Map<String, List<ItemLike>> items = new LinkedHashMap<>();
        items.put("orichalcum", List.of(ModBlocks.PERIDOTITE_ORICHALCUM_ORE, ModItems.RAW_ORICHALCUM));
        items.put("adamantite", List.of(ModBlocks.KIMBERLITE_ADAMANTITE_ORE,
                ModBlocks.BRECCIA_ADAMANTITE_ORE, ModItems.RAW_ADAMANTITE,
                ModBlocks.ADAMANTITE_PLACER_GRAVEL, ModBlocks.ADAMANTITE_PLACER_SAND));
        items.put("carmot", List.of(ModBlocks.CAP_CARMOT_ORE, ModBlocks.GYPSUM_CARMOT_ORE, ModItems.RAW_CARMOT));
        items.put("quadrillum", List.of(ModBlocks.BANDED_QUADRILLUM_ORE,
                ModBlocks.METEORITE_QUADRILLUM_ORE, ModItems.RAW_QUADRILLUM,
                ModBlocks.QUADRILLUM_PLACER_GRAVEL, ModBlocks.QUADRILLUM_PLACER_SAND));
        items.put("truesilver", List.of(ModBlocks.VEIN_QUARTZ_TRUESILVER_ORE, ModItems.RAW_TRUESILVER,
                ModBlocks.TRUESILVER_PLACER_GRAVEL, ModBlocks.TRUESILVER_PLACER_SAND));
        items.put("aquarium", List.of(ModBlocks.LAKE_AQUARIUM_ORE, ModItems.RAW_AQUARIUM));
        items.put("banglum", List.of(ModBlocks.CLINKER_BANGLUM_ORE, ModItems.RAW_BANGLUM));
        items.put("morkite", List.of(ModBlocks.MORKITE_BUDDING_COAL, ModBlocks.MORKITE_BUDDING_ANTHRACITE,
                ModBlocks.SMALL_MORKITE_BUD, ModBlocks.MEDIUM_MORKITE_BUD, ModBlocks.LARGE_MORKITE_BUD,
                ModBlocks.MORKITE_CLUSTER, ModItems.MORKITE_CRYSTAL));
        items.put("prometheum", List.of(ModBlocks.PROMETHEUM_ROOT_SOIL, ModItems.RAW_PROMETHEUM));
        items.put("starrite", List.of(ModBlocks.MELT_GLASS_STARRITE_ORE, ModBlocks.STREWN_STARRITE_ORE,
                ModItems.STARRITE_CRYSTAL,
                ModBlocks.STARRITE_PLACER_GRAVEL, ModBlocks.STARRITE_PLACER_SAND));
        items.put("stellarite", List.of(ModBlocks.STELLARITE_ORE, ModItems.STELLARITE_PIECE_RAW));
        items.put("unobtainium", List.of(ModBlocks.METEORITE_UNOBTAINIUM_ORE, ModItems.RAW_UNOBTAINIUM));
        items.put("runic_stone", List.of(ModBlocks.LEY_RUNIC_STONE_ORE, ModItems.RUNIC_SHARD));
        items.put("arcane_crystal", List.of(ModBlocks.LEY_ARCANE_CRYSTAL_ORE, ModItems.ARCANE_CRYSTAL_RAW));
        items.put("runite", List.of(ModBlocks.LEY_RUNITE_ORE, ModItems.RAW_RUNITE));
        items.put("lunar", List.of(ModBlocks.LUNAR_ORE, ModItems.LUNAR_SHARD));
        items.put("verglas", List.of(ModBlocks.VERGLAS_CRUST, ModItems.VERGLAS_SHARD));
        return items;
    }

    /**
     * Lists the items of fantasy ores none of whose mods is loaded.
     *
     * @return items left out of the creative tab
     */
    private static Set<Item> missingFantasyItems() {
        return fantasyItems().entrySet().stream()
                .filter(ore -> !OreConfig.registry().ores().get(ore.getKey()).available(ModList.get()::isLoaded))
                .flatMap(ore -> ore.getValue().stream()).map(ItemLike::asItem).collect(Collectors.toSet());
    }

    /**
     * Turns items into single stacks.
     *
     * @param items items in display order
     * @return one stack per item
     */
    private static List<ItemStack> stacks(ItemLike... items) {
        return Arrays.stream(items).map(ItemStack::new).toList();
    }

    /**
     * Gives one enchanted book per level of trail sense.
     *
     * @param holders registry lookup
     * @return the books, empty if the enchantment is missing
     */
    private static List<ItemStack> trailSenseBooks(HolderLookup.Provider holders) {
        List<ItemStack> books = new ArrayList<>();
        holders.lookupOrThrow(Registries.ENCHANTMENT).get(PanEnchantments.TRAIL_SENSE).ifPresent(enchantment -> {
            for (int level = 1; level <= enchantment.value().getMaxLevel(); level++) {
                books.add(EnchantedBookItem.createForEnchantment(new EnchantmentInstance(enchantment, level)));
            }
        });
        return books;
    }

    /**
     * Registers the creative tab on the mod event bus.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        TABS.register(modBus);
    }
}
