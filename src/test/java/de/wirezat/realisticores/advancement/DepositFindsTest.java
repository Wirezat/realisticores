package de.wirezat.realisticores.advancement;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.Deposits;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.world.level.block.Block;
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
}
