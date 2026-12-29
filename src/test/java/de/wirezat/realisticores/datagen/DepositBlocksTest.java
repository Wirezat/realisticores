package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.ore.Deposit;
import de.wirezat.realisticores.ore.OreDefinition;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;
import org.junit.jupiter.api.Test;

class DepositBlocksTest {
    @Test
    void everyRockAndOreBelongsToADeposit() {
        Map<String, OreDefinition> ores = OreConfig.registry().ores();
        Set<String> found = OreConfig.registry().deposits().values().stream().flatMap(deposit -> Stream.concat(
                deposit.rocks().stream(), deposit.minerals().stream().flatMap(mineral -> Stream.of(
                        List.of(ores.get(mineral.ore()).block()), mineral.zoneBlocks().values(),
                        ores.get(mineral.ore()).finds()).flatMap(Collection::stream)))).collect(Collectors.toSet());
        Set<DeferredBlock<? extends Block>> crafted = Set.of(ModBlocks.CRYSTAL_PRESS, ModBlocks.DEPLETED_RUNITE_ROCK);
        assertEquals(List.of(), Stream.concat(Resources.ROCKS.stream().map(Resources.Rock::block),
                Resources.ORES.stream().map(Resources.Ore::block)).filter(block -> !crafted.contains(block))
                .map(block -> block.getId().toString()).filter(id -> !found.contains(id)).toList());
    }

    @Test
    void everyRockAndFindExists() {
        Stream<String> rocks = OreConfig.registry().deposits().values().stream().map(Deposit::rocks)
                .flatMap(List::stream);
        Stream<String> finds = OreConfig.registry().ores().values().stream().map(OreDefinition::finds)
                .flatMap(List::stream);
        assertEquals(List.of(), Stream.concat(rocks, finds)
                .filter(id -> !BuiltInRegistries.ITEM.containsKey(ResourceLocation.parse(id))).toList());
    }
}
