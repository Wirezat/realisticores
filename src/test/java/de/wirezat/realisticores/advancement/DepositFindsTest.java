package de.wirezat.realisticores.advancement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.TestOres;
import de.wirezat.realisticores.ore.DepositRegistry;
import de.wirezat.realisticores.ore.DepositSwitch;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.Deposits;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.Test;

class DepositFindsTest {
    @Test
    void everyDepositHasBlocksThatProveItAlone() {
        Map<Block, String> owners = new HashMap<>();
        for (DepositType type : Deposits.ALL) {
            Set<Block> blocks = DepositFinds.blocks(type.id());
            assertFalse(blocks.isEmpty(), type.id());
            blocks.forEach(block -> assertNull(owners.put(block, type.id()), block.toString()));
        }
        assertFalse(owners.containsKey(ModBlocks.CHROMITITE.get()));
        assertFalse(owners.containsKey(ModBlocks.PERIDOTITE_ORICHALCUM_ORE.get()));
        assertFalse(owners.containsKey(ModBlocks.BLACK_SHALE_PYRITE_ORE.get()));
    }

    @Test
    void surfaceVariantsAndRocksCount() {
        assertTrue(DepositFinds.blocks("bog_iron").contains(ModBlocks.GRASSY_BOG_IRON_ORE.get()));
        assertTrue(DepositFinds.blocks("coal_basin").contains(ModBlocks.BURNING_COAL_SEAM.get()));
        assertEquals(Set.of(ModBlocks.SERPENTINITE.get()), DepositFinds.blocks("ophiolite"));
        assertTrue(DepositFinds.blocks("ley_line").contains(ModBlocks.LEY_STONE.get()));
    }
    @Test
    void switchedOffDepositsAreCredited() {
        assertEquals(Set.of(), DepositFinds.missing(id -> true));
        assertEquals(Set.of("laterite"), DepositFinds.missing(id -> !id.equals("laterite")));
        assertEquals(Set.of("impact_crater", "ley_line"), DepositFinds.missing(id -> !id.equals("impact_crater")));
    }

    @Test
    void nothingIsCreditedWhenEveryDepositIsOff() {
        assertEquals(Set.of(), DepositFinds.missing(id -> false));
    }

    @Test
    void onlyLeyLinesAreMissingWithoutFantasyOres() {
        assertEquals(Set.of("ley_line"), missing(TestOres.fantasy()));
        assertEquals(Set.of(), missing(Set.of()));
    }

    @Test
    void aBlockNamesItsOreAndDeposit() {
        Block vein = BuiltInRegistries.BLOCK.get(ResourceLocation.parse("realisticores:vein_quartz_cassiterite_ore"));
        assertEquals(Set.of("cassiterite"), DepositFinds.ores(vein));
        assertEquals(Optional.of("granite_greisen"), DepositFinds.depositOf(vein));
        assertEquals(Optional.empty(), DepositFinds.depositOf(Blocks.STONE));
    }

    private static Set<String> missing(Set<String> off) {
        DepositRegistry registry = OreConfig.registry();
        Set<String> on = registry.ores().keySet().stream().filter(ore -> !off.contains(ore))
                .collect(Collectors.toSet());
        Map<String, DepositSwitch> switches = registry.deposits().keySet().stream().collect(
                Collectors.toMap(id -> id, id -> new DepositSwitch(true, on)));
        OreConfig.Resolved resolved = OreConfig.resolve(registry, List.of(), List.of(), List.of(), switches,
                List.of());
        return DepositFinds.missing(id -> DepositFinds.findable(resolved, id));
    }
}
