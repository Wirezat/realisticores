package de.wirezat.realisticores;

import de.wirezat.realisticores.config.ConfigValues;
import de.wirezat.realisticores.laterite.Laterite;
import de.wirezat.realisticores.ophiolite.Ophiolite;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.Deposit;
import de.wirezat.realisticores.ore.DepositRegistry;
import de.wirezat.realisticores.ore.DepositSetup;
import de.wirezat.realisticores.ore.DepositSwitch;
import de.wirezat.realisticores.ore.Indicator;
import de.wirezat.realisticores.ore.Mineral;
import de.wirezat.realisticores.ore.Placer;
import de.wirezat.realisticores.placer.PlacerParams;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Common config: which deposits and ores this mod places, which block each uses, and which ores are suppressed. */
public final class OreConfig {
    public static final ModConfigSpec SPEC;
    public static final ModConfigSpec.BooleanValue BOOK_GIFT;

    private static final ModConfigSpec.ConfigValue<List<? extends String>> SUPPRESSED_ORES;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> EXEMPT_MODS;
    private static final ModConfigSpec.ConfigValue<List<? extends String>> FEATURE_ORES;
    private static final Map<String, ModConfigSpec.BooleanValue> DEPOSIT_ENABLED = new LinkedHashMap<>();
    private static final Map<String, Map<String, ModConfigSpec.BooleanValue>> ORE_ENABLED = new LinkedHashMap<>();
    private static final ModConfigSpec.ConfigValue<List<? extends String>> ORE_OVERRIDES;
    private static final Map<String, Supplier<Double>> ABUNDANCE = new LinkedHashMap<>();
    private static final Map<String, Supplier<Double>> SIZE = new LinkedHashMap<>();
    private static final Map<String, Supplier<Boolean>> REFINING = new LinkedHashMap<>();
    private static final Supplier<Boolean> PLACERS;
    private static final DepositRegistry REGISTRY = DepositRegistry.load();

    private static volatile Resolved cachedResolved;

    /**
     * Config values resolved against the shipped ore data.
     *
     * @param matcher natural ore generation to suppress: the configured list plus the tags of every enabled ore
     * @param active ids of the deposits that are switched on
     * @param minerals minerals of each active deposit with the block each one places, by deposit id
     */
    public record Resolved(OreMatcher matcher, Set<String> active, Map<String, List<ActiveMineral>> minerals) {
        /**
         * Tells whether a deposit generates.
         *
         * @param deposit deposit id
         * @return true if the deposit is switched on, whichever of its ores are
         */
        public boolean active(String deposit) {
            return active.contains(deposit);
        }

        /**
         * Gives the minerals a deposit places.
         *
         * @param deposit deposit id
         * @return enabled ores and replacements of disabled ones, empty while the deposit is inactive
         */
        public List<ActiveMineral> minerals(String deposit) {
            return minerals.getOrDefault(deposit, List.of());
        }

        /**
         * Lists the indicators of a deposit whose placer ore switch is off, so neither their grains nor placers form.
         *
         * @param deposit deposit id
         * @return indicator ids tied to an ore that is switched off
         */
        public Set<String> indicatorsOff(String deposit) {
            Deposit data = REGISTRY.deposits().get(deposit);
            if (data == null) {
                return Set.of();
            }
            List<ActiveMineral> on = minerals(deposit);
            return data.indicators().stream()
                    .filter(indicator -> indicator.placer().flatMap(Placer::ore)
                            .filter(ore -> on.stream().noneMatch(m -> m.ore().equals(ore) && m.enabled())).isPresent())
                    .map(Indicator::id).collect(Collectors.toSet());
        }
    }

    static {
        ModConfigSpec.Builder builder = new ModConfigSpec.Builder();
        SUPPRESSED_ORES = builder
                .comment("Ore generation to suppress. Entries are block ids (minecraft:iron_ore)",
                        "or block tags prefixed with # (#c:ores). A feature is suppressed when",
                        "any of its ore targets matches an entry. The tags of every enabled ore",
                        "(e.g. #c:ores/chalcopyrite, #c:ores/copper) are suppressed automatically.")
                .defineListAllowEmpty("suppressedOres", List.of(), () -> "minecraft:iron_ore",
                        OreConfig::isValidSuppression);
        EXEMPT_MODS = builder
                .comment("Mod ids kept out of the suppression by tag: their ore features and their ore blocks",
                        "generate as usual. Block ids listed one by one in suppressedOres are still suppressed.")
                .defineListAllowEmpty("exemptMods", List.of("alexscaves", "spectrum"), () -> "create",
                        entry -> entry instanceof String text && ResourceLocation.isValidNamespace(text));
        FEATURE_ORES = builder
                .comment("Ore generation whose config does not name its ore block, as feature=block. Such a",
                        "feature is suppressed whenever an ore feature placing that block would be.")
                .defineListAllowEmpty("featureOres", List.of(), () -> "othermod:ore_patch=othermod:some_ore",
                        OreConfig::isValidFeatureOre);
        ORE_OVERRIDES = builder
                .comment("Replaces the block placed for an ore, as ore=block, e.g. peridot=othermod:peridot_ore.")
                .defineListAllowEmpty("oreBlockOverrides", List.of(), () -> "peridot=othermod:peridot_ore",
                        OreConfig::isValidOverride);
        builder.comment("Which deposits generate and which ores each of them carries.",
                "A deposit that is on always forms with its rocks and soils. An ore that is off is replaced by",
                "the rock of its zone or its replacement block, so the deposit stays whole; hints that drop the",
                "ore itself, like loose coal or limonite pieces, disappear with it.").push("deposits");
        for (Deposit deposit : REGISTRY.deposits().values()) {
            builder.push(deposit.id());
            DEPOSIT_ENABLED.put(deposit.id(), builder.define("enabled", true));
            ABUNDANCE.put(deposit.id(), ConfigValues.decimal(builder, "abundance", 1.0, 0.01, 10.0,
                    "How often the deposit forms, as a factor on its realistic frequency."));
            if (!deposit.id().equals(Laterite.ID)) {
                SIZE.put(deposit.id(), ConfigValues.decimal(builder, "size", 1.0, 0.5, 2.0,
                        "Lateral size of a single deposit as a factor; thicknesses and depths stay."));
            }
            if (deposit.id().equals(Ophiolite.ID)) {
                REFINING.put("osmium", ConfigValues.flag(builder, "osmium", true,
                        "Osmiridium and nitratine give raw osmium at the crafting table."));
                REFINING.put("iridium", ConfigValues.flag(builder, "iridium", true,
                        "Osmiridium roasts to raw iridium in furnace and blast furnace."));
            }
            Map<String, ModConfigSpec.BooleanValue> ores = new LinkedHashMap<>();
            deposit.minerals().stream().map(Mineral::ore).distinct()
                    .forEach(ore -> ores.put(ore, builder.define(ore, true)));
            ORE_ENABLED.put(deposit.id(), ores);
            builder.pop();
        }
        builder.pop();
        builder.comment("Placers: gravel and sand rich in a heavy mineral where an indicator trail meets water",
                "or a slope break. Share and yield of each mineral are set in the deposit data.").push("placer");
        PLACERS = ConfigValues.flag(builder, "enabled", PlacerParams.defaults().enabled(),
                "Whether placers generate.");
        builder.pop();
        builder.push("book");
        BOOK_GIFT = builder.comment("Whether each player gets a field book on their first login.").define("gift", true);
        builder.pop();
        SPEC = builder.build();
    }

    private OreConfig() {
    }

    /**
     * Gives the ores and deposits shipped with the mod.
     *
     * @return the registry loaded at startup
     */
    public static DepositRegistry registry() {
        return REGISTRY;
    }

    /**
     * Checks an entry of the suppressed ore list.
     *
     * @param entry config value
     * @return true for a block id or a block tag id prefixed with {@code #}
     */
    private static boolean isValidSuppression(Object entry) {
        if (!(entry instanceof String text)) {
            return false;
        }
        return ResourceLocation.tryParse(text.startsWith("#") ? text.substring(1) : text) != null;
    }

    /**
     * Checks an entry of the feature ore list.
     *
     * @param entry config value
     * @return true for {@code feature=block} with a valid feature id and block id
     */
    private static boolean isValidFeatureOre(Object entry) {
        if (!(entry instanceof String text)) {
            return false;
        }
        int split = text.indexOf('=');
        return split > 0 && ResourceLocation.tryParse(text.substring(0, split)) != null
                && ResourceLocation.tryParse(text.substring(split + 1)) != null;
    }

    /**
     * Checks an ore id of the config.
     *
     * @param entry config value
     * @return true for lower case letters, digits and underscores
     */
    private static boolean isValidOreId(Object entry) {
        return entry instanceof String text && text.matches("[a-z0-9_]+");
    }

    /**
     * Checks an entry of the block override list.
     *
     * @param entry config value
     * @return true for {@code ore=block} with a valid ore id and block id
     */
    private static boolean isValidOverride(Object entry) {
        if (!(entry instanceof String text)) {
            return false;
        }
        int split = text.indexOf('=');
        return split > 0 && isValidOreId(text.substring(0, split))
                && ResourceLocation.tryParse(text.substring(split + 1)) != null;
    }

    /**
     * Gives the placer settings.
     *
     * @return the current placer settings
     */
    public static PlacerParams placer() {
        PlacerParams d = PlacerParams.defaults();
        return new PlacerParams(PLACERS.get(), d.minDensity(), d.depth(), d.slopeDistance(), d.slopeDrop(),
                d.flatDrop());
    }

    /**
     * Gives the frequency factor of a deposit.
     *
     * @param deposit deposit id
     * @return factor on the realistic frequency, 1 for the default
     */
    public static double abundance(String deposit) {
        return ABUNDANCE.get(deposit).get();
    }

    /**
     * Gives the size factor of a deposit.
     *
     * @param deposit deposit id, any but laterite
     * @return factor on the lateral size of a single deposit, 1 for the default
     */
    public static double size(String deposit) {
        return SIZE.get(deposit).get();
    }

    /**
     * Tells whether the refining of osmiridium into a metal is switched on.
     *
     * @param metal metal the recipe yields, {@code osmium} or {@code iridium}
     * @return true while the switch of the metal is on, false for an unknown metal
     */
    public static boolean refines(String metal) {
        Supplier<Boolean> on = REFINING.get(metal);
        return on != null && on.get();
    }

    /**
     * Gives the config values resolved against the shipped ore data.
     *
     * @return the resolved setup, rebuilt after the config changed
     */
    public static Resolved resolved() {
        Resolved resolved = cachedResolved;
        if (resolved == null) {
            Map<String, DepositSwitch> switches = new HashMap<>();
            DEPOSIT_ENABLED.forEach((deposit, enabled) -> switches.put(deposit, new DepositSwitch(enabled.get(),
                    ORE_ENABLED.get(deposit).entrySet().stream().filter(ore -> ore.getValue().get())
                            .map(Map.Entry::getKey).collect(Collectors.toSet()))));
            resolved = resolve(REGISTRY, SUPPRESSED_ORES.get(), EXEMPT_MODS.get(), FEATURE_ORES.get(), switches,
                    ORE_OVERRIDES.get(), ModList.get()::isLoaded);
            cachedResolved = resolved;
        }
        return resolved;
    }

    /** Drops the resolved values so the next use rebuilds them from the config. */
    public static void invalidate() {
        cachedResolved = null;
    }

    /**
     * Returns the matcher of ores whose natural generation is suppressed.
     *
     * @return matcher for the current config
     */
    public static OreMatcher matcher() {
        return resolved().matcher();
    }

    /**
     * Resolves the config values against the ore data.
     *
     * @param registry the shipped ores and deposits
     * @param suppressed configured ore generation to suppress
     * @param exemptMods configured mod ids kept out of the suppression by tag
     * @param featureOres configured feature=block entries of ore generation that is no ore feature
     * @param switches deposit and ore switches by deposit id; deposits without an entry are off
     * @param overrides configured ore=block replacements of the default ore blocks
     * @param modLoaded tells whether a mod id is loaded; ores whose mods are all missing count as switched off
     * @return the resolved setup
     */
    public static Resolved resolve(DepositRegistry registry, List<? extends String> suppressed,
            List<? extends String> exemptMods, List<? extends String> featureOres,
            Map<String, DepositSwitch> switches, List<? extends String> overrides, Predicate<String> modLoaded) {
        Map<String, String> overrideBlocks = new HashMap<>();
        for (String entry : overrides) {
            int split = entry.indexOf('=');
            overrideBlocks.put(entry.substring(0, split), entry.substring(split + 1));
        }
        Set<String> active = new HashSet<>();
        Set<String> enabledOres = new HashSet<>();
        Map<String, List<ActiveMineral>> minerals = new HashMap<>();
        for (Deposit deposit : registry.deposits().values()) {
            DepositSwitch on = switches.get(deposit.id());
            if (on == null || !on.enabled()) {
                continue;
            }
            Set<String> available = on.ores().stream()
                    .filter(id -> !registry.ores().containsKey(id) || registry.ores().get(id).available(modLoaded))
                    .collect(Collectors.toSet());
            active.add(deposit.id());
            enabledOres.addAll(available);
            minerals.put(deposit.id(), DepositSetup.activeMinerals(deposit, registry, available, overrideBlocks));
        }
        List<String> suppressedEntries = new ArrayList<>(suppressed);
        enabledOres.stream()
                .filter(id -> registry.ores().containsKey(id))
                .flatMap(id -> registry.ores().get(id).tags().stream())
                .forEach(tag -> suppressedEntries.add("#" + tag));
        enabledOres.stream()
                .filter(id -> registry.ores().containsKey(id))
                .flatMap(id -> registry.ores().get(id).suppresses().stream())
                .forEach(suppressedEntries::add);
        return new Resolved(new OreMatcher(suppressedEntries, exemptMods, featureOres), Set.copyOf(active),
                Map.copyOf(minerals));
    }
}
