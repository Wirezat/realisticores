package de.wirezat.realisticores.forge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import de.wirezat.realisticores.ModBlocks;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.AnvilBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.junit.jupiter.api.Test;

class BronzeAnvilTest {
    @Test
    void damageLeadsThroughTheStagesAndKeepsTheFacing() {
        BlockState chipped = AnvilBlock.damage(facingEast(ModBlocks.BRONZE_ANVIL.get()));
        assertEquals(facingEast(ModBlocks.CHIPPED_BRONZE_ANVIL.get()), chipped);
        BlockState damaged = AnvilBlock.damage(chipped);
        assertEquals(facingEast(ModBlocks.DAMAGED_BRONZE_ANVIL.get()), damaged);
        assertNull(AnvilBlock.damage(damaged));
    }

    private static BlockState facingEast(AnvilBlock anvil) {
        return anvil.defaultBlockState().setValue(AnvilBlock.FACING, Direction.EAST);
    }
}
