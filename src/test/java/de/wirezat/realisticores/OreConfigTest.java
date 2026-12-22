package de.wirezat.realisticores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.beachplacer.BeachPlacer;
import de.wirezat.realisticores.bogiron.BogIronDeposit;
import de.wirezat.realisticores.coal.CoalBasin;
import de.wirezat.realisticores.evaporite.EvaporiteBasin;
import de.wirezat.realisticores.greisen.GraniteGreisen;
import de.wirezat.realisticores.ironformation.IronFormationDeposit;
import de.wirezat.realisticores.kimberlite.KimberlitePipe;
import de.wirezat.realisticores.laterite.Laterite;
import de.wirezat.realisticores.mafic.MaficIntrusion;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.Deposit;
import de.wirezat.realisticores.ore.DepositRegistry;
import de.wirezat.realisticores.ore.DepositSwitch;
import de.wirezat.realisticores.ore.Mineral;
import de.wirezat.realisticores.ore.OreDefinition;
import de.wirezat.realisticores.saltpan.SaltPan;
import de.wirezat.realisticores.veins.OreVeins;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;
import java.util.stream.Collectors;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.OreConfiguration;
import net.minecraft.world.level.levelgen.structure.templatesystem.BlockMatchTest;
import org.junit.jupiter.api.Test;

class OreConfigTest {
    private static OreConfig.Resolved resolve(Map<String, DepositSwitch> switches) {
        return OreConfig.resolve(DepositRegistry.load(), List.of(), List.of(), List.of(), switches, List.of(),
                mod -> true);
    }

    private static OreConfig.Resolved resolveFantasy(Predicate<String> modLoaded) {
        Deposit deposit = new Deposit("test_deposit", List.of(new Mineral("test_fantasy", List.of("ZONE"), 0.1, false,
                Map.of(), "minecraft:stone")), List.of());
        DepositRegistry registry = new DepositRegistry(Map.of("test_fantasy", new OreDefinition("test_fantasy",
                "minecraft:emerald_ore", List.of("c:ores/test_fantasy"), 0, 0, List.of("mod_a", "mod_b"),
                List.of())), Map.of("test_deposit", deposit));
        return OreConfig.resolve(registry, List.of(), List.of(), List.of(),
                Map.of("test_deposit", new DepositSwitch(true, Set.of("test_fantasy"))), List.of(), modLoaded);
    }

    private static OreMatcher resolveLunar(Predicate<String> modLoaded) {
        Deposit deposit = new Deposit("test_deposit", List.of(new Mineral("lunar", List.of("ZONE"), 0.1, false,
                Map.of(), "minecraft:stone")), List.of());
        DepositRegistry registry = new DepositRegistry(Map.of("lunar", new OreDefinition("lunar",
                "minecraft:emerald_ore", List.of(), 0, 0, List.of("soulsweapons"),
                List.of("minecraft:emerald_ore"))), Map.of("test_deposit", deposit));
        return OreConfig.resolve(registry, List.of(), List.of(), List.of(),
                Map.of("test_deposit", new DepositSwitch(true, Set.of("lunar"))), List.of(), modLoaded).matcher();
    }

    private static void bindFantasyTag() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/test_fantasy")),
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.EMERALD_ORE))));
    }

    @Test
    void moonstoneOreIsSuppressedByBlockId() {
        bindFantasyTag();
        assertTrue(resolveLunar("soulsweapons"::equals).suppresses(Level.OVERWORLD,
                Holder.direct(ore(Blocks.EMERALD_ORE))));
        assertFalse(resolveLunar(mod -> false).suppresses(Level.OVERWORLD, Holder.direct(ore(Blocks.EMERALD_ORE))));
    }

    @Test
    void oreOfAMissingModLeavesTheZoneRock() {
        bindFantasyTag();
        OreConfig.Resolved resolved = resolveFantasy(mod -> false);
        assertTrue(resolved.minerals("test_deposit").stream()
                .noneMatch(m -> m.ore().equals("test_fantasy") && m.enabled()));
        assertFalse(resolved.matcher().suppresses(Level.OVERWORLD, Holder.direct(ore(Blocks.EMERALD_ORE))));
    }

    @Test
    void oreNeedsOnlyOneOfItsMods() {
        bindFantasyTag();
        OreConfig.Resolved resolved = resolveFantasy("mod_b"::equals);
        assertTrue(resolved.minerals("test_deposit").stream()
                .anyMatch(m -> m.ore().equals("test_fantasy") && m.enabled()));
        assertTrue(resolved.matcher().suppresses(Level.OVERWORLD, Holder.direct(ore(Blocks.EMERALD_ORE))));
    }

    @Test
    void disabledOreTakesTheReplacementFromTheDepositData() {
        OreConfig.Resolved resolved = resolve(Map.of(CoalBasin.ID, new DepositSwitch(true, Set.of())));
        assertTrue(resolved.minerals(CoalBasin.ID).stream()
                .anyMatch(mineral -> mineral.ore().equals("coal")
                        && mineral.block().equals("realisticores:black_shale")));
    }

    @Test
    void depositIsOnWithoutAnyOfItsOres() {
        OreConfig.Resolved resolved = resolve(Map.of(CoalBasin.ID, new DepositSwitch(true, Set.of())));
        assertTrue(resolved.active(CoalBasin.ID));
        assertTrue(resolved.minerals(CoalBasin.ID).stream().noneMatch(ActiveMineral::enabled));
    }

    @Test
    void depositThatIsOffDoesNotExist() {
        OreConfig.Resolved resolved = resolve(Map.of(KimberlitePipe.ID,
                new DepositSwitch(false, Set.of("diamond", "peridot"))));
        assertFalse(resolved.active(KimberlitePipe.ID));
        assertEquals(List.of(), resolved.minerals(KimberlitePipe.ID));
    }

    @Test
    void oreSwitchesArePerDeposit() {
        OreConfig.Resolved resolved = resolve(Map.of(CoalBasin.ID, new DepositSwitch(true, Set.of("siderite")),
                BogIronDeposit.ID, new DepositSwitch(true, Set.of("bog_iron"))));
        assertTrue(resolved.minerals(CoalBasin.ID).stream()
                .anyMatch(mineral -> mineral.ore().equals("siderite") && mineral.enabled()));
        assertTrue(resolved.minerals(BogIronDeposit.ID).stream()
                .noneMatch(mineral -> mineral.ore().equals("siderite") && mineral.enabled()));
    }

    @Test
    void disabledOreSilencesItsIndicator() {
        OreConfig.Resolved resolved = resolve(Map.of(KimberlitePipe.ID,
                new DepositSwitch(true, Set.of("peridot", "bort", "graphite"))));
        assertTrue(resolved.indicatorsOff(KimberlitePipe.ID).contains("diamond"));
        assertFalse(resolved.indicatorsOff(KimberlitePipe.ID).contains("ilmenite"));
    }

    @Test
    void fantasyGrainsVanishWithoutTheirMod() {
        Map<String, String> grains = Map.of(KimberlitePipe.ID, "adamantite", OreVeins.ID, "truesilver",
                IronFormationDeposit.ID, "quadrillum");
        Map<String, DepositSwitch> on = grains.keySet().stream().collect(Collectors.toMap(id -> id,
                id -> new DepositSwitch(true, OreConfig.registry().deposits().get(id).minerals().stream()
                        .map(Mineral::ore).collect(Collectors.toSet()))));
        OreConfig.Resolved without = OreConfig.resolve(DepositRegistry.load(), List.of(), List.of(), List.of(), on,
                List.of(), mod -> false);
        OreConfig.Resolved with = OreConfig.resolve(DepositRegistry.load(), List.of(), List.of(), List.of(), on,
                List.of(), mod -> true);
        grains.forEach((deposit, grain) -> {
            assertTrue(without.indicatorsOff(deposit).contains(grain), grain);
            assertFalse(with.indicatorsOff(deposit).contains(grain), grain);
        });
    }

    @Test
    void skarnOresLeaveIronAndCopperAlone() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/iron")),
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.IRON_ORE)),
                TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/copper")),
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.COPPER_ORE))));
        DepositRegistry registry = DepositRegistry.load();
        Set<String> ores = registry.deposits().get(GraniteGreisen.ID).minerals().stream().map(m -> m.ore())
                .collect(Collectors.toSet());
        OreMatcher matcher = OreConfig.resolve(registry, List.of(), List.of(), List.of(),
                Map.of(GraniteGreisen.ID, new DepositSwitch(true, ores)), List.of(), mod -> true).matcher();
        for (Block vanilla : List.of(Blocks.IRON_ORE, Blocks.COPPER_ORE)) {
            ConfiguredFeature<?, ?> feature = new ConfiguredFeature<>(Feature.ORE,
                    new OreConfiguration(new BlockMatchTest(Blocks.STONE), vanilla.defaultBlockState(), 9));
            assertFalse(matcher.suppresses(Level.OVERWORLD, Holder.direct(feature)), vanilla.toString());
        }
    }

    @Test
    void enabledOresSuppressVanillaOresOfTheirMetal() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/iron")),
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.IRON_ORE)),
                TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/copper")),
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.COPPER_ORE)),
                TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/gold")),
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.GOLD_ORE))));
        DepositRegistry registry = DepositRegistry.load();
        Map<String, DepositSwitch> allOn = registry.deposits().values().stream().collect(Collectors.toMap(
                deposit -> deposit.id(), deposit -> new DepositSwitch(true, deposit.minerals().stream()
                        .map(mineral -> mineral.ore()).collect(Collectors.toSet()))));
        OreMatcher matcher =
                OreConfig.resolve(registry, List.of(), List.of(), List.of(), allOn, List.of(), mod -> true)
                        .matcher();
        for (Block vanilla : List.of(Blocks.IRON_ORE, Blocks.COPPER_ORE, Blocks.GOLD_ORE)) {
            ConfiguredFeature<?, ?> feature = new ConfiguredFeature<>(Feature.ORE,
                    new OreConfiguration(new BlockMatchTest(Blocks.STONE), vanilla.defaultBlockState(), 9));
            assertTrue(matcher.suppresses(Level.OVERWORLD, Holder.direct(feature)), vanilla.toString());
        }
    }

    @Test
    void lateriteSuppressesAluminumAndNickel() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/aluminum")),
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.EMERALD_ORE)),
                TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/nickel")),
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.LAPIS_ORE))));
        DepositRegistry registry = DepositRegistry.load();
        Set<String> ores = registry.deposits().get(Laterite.ID).minerals().stream().map(m -> m.ore())
                .collect(Collectors.toSet());
        OreMatcher on = OreConfig.resolve(registry, List.of(), List.of(), List.of(),
                Map.of(Laterite.ID, new DepositSwitch(true, ores)), List.of(), mod -> true).matcher();
        OreMatcher off = OreConfig.resolve(registry, List.of(), List.of(), List.of(),
                Map.of(Laterite.ID, new DepositSwitch(false, ores)), List.of(), mod -> true).matcher();
        for (Block standIn : List.of(Blocks.EMERALD_ORE, Blocks.LAPIS_ORE)) {
            ConfiguredFeature<?, ?> feature = new ConfiguredFeature<>(Feature.ORE,
                    new OreConfiguration(new BlockMatchTest(Blocks.STONE), standIn.defaultBlockState(), 9));
            assertTrue(on.suppresses(Level.OVERWORLD, Holder.direct(feature)), standIn.toString());
            assertFalse(off.suppresses(Level.OVERWORLD, Holder.direct(feature)), standIn.toString());
        }
    }

    @Test
    void beachPlacerSuppressesMonaziteOnlyWhileMonaziteIsOn() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/monazite")),
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.EMERALD_ORE)),
                TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/titanium")),
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.LAPIS_ORE))));
        DepositRegistry registry = DepositRegistry.load();
        OreMatcher monaziteOff = OreConfig.resolve(registry, List.of(), List.of(), List.of(),
                Map.of(BeachPlacer.ID, new DepositSwitch(true, Set.of("beach_ilmenite", "zircon"))), List.of(),
                mod -> true).matcher();
        assertFalse(monaziteOff.suppresses(Level.OVERWORLD, Holder.direct(ore(Blocks.EMERALD_ORE))));
        assertTrue(monaziteOff.suppresses(Level.OVERWORLD, Holder.direct(ore(Blocks.LAPIS_ORE))));
    }

    private static ConfiguredFeature<?, ?> ore(Block block) {
        return new ConfiguredFeature<>(Feature.ORE,
                new OreConfiguration(new BlockMatchTest(Blocks.STONE), block.defaultBlockState(), 9));
    }

    @Test
    void evaporiteSuppressesSaltEmeraldPotashAndSulfur() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Map<String, Block> standIns = Map.of("c:ores/salt", Blocks.EMERALD_ORE, "c:ores/emerald", Blocks.LAPIS_ORE,
                "c:ores/potassiumchloride", Blocks.REDSTONE_ORE, "c:ores/sulfur", Blocks.GOLD_ORE, "c:ores/sylvite",
                Blocks.DIAMOND_ORE);
        BuiltInRegistries.BLOCK.bindTags(standIns.entrySet().stream().collect(Collectors.toMap(
                e -> TagKey.create(Registries.BLOCK, ResourceLocation.parse(e.getKey())),
                e -> List.of(BuiltInRegistries.BLOCK.wrapAsHolder(e.getValue())))));
        DepositRegistry registry = DepositRegistry.load();
        Set<String> ores = registry.deposits().get(EvaporiteBasin.ID).minerals().stream().map(m -> m.ore())
                .collect(Collectors.toSet());
        OreMatcher on = OreConfig.resolve(registry, List.of(), List.of(), List.of(),
                Map.of(EvaporiteBasin.ID, new DepositSwitch(true, ores)), List.of(), mod -> true).matcher();
        OreMatcher off = OreConfig.resolve(registry, List.of(), List.of(), List.of(),
                Map.of(EvaporiteBasin.ID, new DepositSwitch(false, ores)), List.of(), mod -> true).matcher();
        for (Block standIn : standIns.values()) {
            ConfiguredFeature<?, ?> feature = new ConfiguredFeature<>(Feature.ORE,
                    new OreConfiguration(new BlockMatchTest(Blocks.STONE), standIn.defaultBlockState(), 9));
            assertTrue(on.suppresses(Level.OVERWORLD, Holder.direct(feature)), standIn.toString());
            assertFalse(off.suppresses(Level.OVERWORLD, Holder.direct(feature)), standIn.toString());
        }
    }

    @Test
    void sperryliteControlsThePlatinumGroup() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        Map<String, Block> standIns = Map.of("c:ores/platinum", Blocks.EMERALD_ORE, "c:ores/iridium", Blocks.LAPIS_ORE,
                "mythicmetals:ores/platinum", Blocks.REDSTONE_ORE, "mythicmetals:ores/palladium", Blocks.GOLD_ORE,
                "mythicmetals:ores/osmium", Blocks.DIAMOND_ORE);
        BuiltInRegistries.BLOCK.bindTags(standIns.entrySet().stream().collect(Collectors.toMap(
                e -> TagKey.create(Registries.BLOCK, ResourceLocation.parse(e.getKey())),
                e -> List.of(BuiltInRegistries.BLOCK.wrapAsHolder(e.getValue())))));
        DepositRegistry registry = DepositRegistry.load();
        Set<String> ores = registry.deposits().get(MaficIntrusion.ID).minerals().stream().map(m -> m.ore())
                .collect(Collectors.toSet());
        Set<String> withoutSperrylite = ores.stream().filter(ore -> !ore.equals("sperrylite"))
                .collect(Collectors.toSet());
        OreMatcher on = OreConfig.resolve(registry, List.of(), List.of(), List.of(),
                Map.of(MaficIntrusion.ID, new DepositSwitch(true, ores)), List.of(), mod -> true).matcher();
        OreMatcher off = OreConfig.resolve(registry, List.of(), List.of(), List.of(),
                Map.of(MaficIntrusion.ID, new DepositSwitch(true, withoutSperrylite)), List.of(), mod -> true)
                .matcher();
        for (Block standIn : standIns.values()) {
            ConfiguredFeature<?, ?> feature = new ConfiguredFeature<>(Feature.ORE,
                    new OreConfiguration(new BlockMatchTest(Blocks.STONE), standIn.defaultBlockState(), 9));
            assertTrue(on.suppresses(Level.OVERWORLD, Holder.direct(feature)), standIn.toString());
            assertFalse(off.suppresses(Level.OVERWORLD, Holder.direct(feature)), standIn.toString());
        }
    }

    @Test
    void saltPanSuppressesSaltpeter() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/saltpeter")),
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.COAL_ORE)),
                TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/niter")),
                List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.COPPER_ORE))));
        DepositRegistry registry = DepositRegistry.load();
        Set<String> ores = registry.deposits().get(SaltPan.ID).minerals().stream().map(m -> m.ore())
                .collect(Collectors.toSet());
        OreMatcher on = OreConfig.resolve(registry, List.of(), List.of(), List.of(),
                Map.of(SaltPan.ID, new DepositSwitch(true, ores)), List.of(), mod -> true).matcher();
        OreMatcher off = OreConfig.resolve(registry, List.of(), List.of(), List.of(),
                Map.of(SaltPan.ID, new DepositSwitch(false, ores)), List.of(), mod -> true).matcher();
        for (Block standIn : List.of(Blocks.COAL_ORE, Blocks.COPPER_ORE)) {
            ConfiguredFeature<?, ?> feature = new ConfiguredFeature<>(Feature.ORE,
                    new OreConfiguration(new BlockMatchTest(Blocks.STONE), standIn.defaultBlockState(), 9));
            assertTrue(on.suppresses(Level.OVERWORLD, Holder.direct(feature)), standIn.toString());
            assertFalse(off.suppresses(Level.OVERWORLD, Holder.direct(feature)), standIn.toString());
        }
    }
}
