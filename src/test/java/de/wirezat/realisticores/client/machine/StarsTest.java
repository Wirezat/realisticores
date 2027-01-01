package de.wirezat.realisticores.client.machine;

import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.smelter.SmelterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.world.level.Level;
import org.junit.jupiter.api.Test;

class StarsTest {
    private static final GlobalPos PLACE = GlobalPos.of(Level.OVERWORLD, BlockPos.ZERO);

    private final SmelterBlockEntity forge =
            new SmelterBlockEntity(BlockPos.ZERO, ModBlocks.PHLEGETHON_FORGE.get().defaultBlockState());

    @Test
    void starsForgetWhenTheSwitchIsOffOrTheForgeIsGone() {
        forge.clock().set(MachineRun.IDLE.withStar(true), 0);
        Stars.tick(forge, PLACE, 0, 10, true);
        assertTrue(Stars.of(forge, 0).isPresent());
        assertTrue(Stars.of(forge, 3).isEmpty());
        Stars.tick(forge, PLACE, 4, 10, false);
        assertTrue(Stars.of(forge, 4).isEmpty());
        Stars.tick(forge, PLACE, 5, 10, true);
        assertTrue(Stars.of(forge, 5).isPresent());
        forge.setRemoved();
        assertTrue(Stars.of(forge, 5).isEmpty());
    }

    @Test
    void aStarLeftAloneStartsAfresh() {
        forge.clock().set(MachineRun.IDLE.withStar(true), 0);
        Stars.tick(forge, PLACE, 0, 10, true);
        StarMind first = Stars.of(forge, 0).orElseThrow();
        Stars.tick(forge, PLACE, 2, 10, true);
        assertSame(first, Stars.of(forge, 2).orElseThrow());
        Stars.tick(forge, PLACE, 600, 10, true);
        assertNotSame(first, Stars.of(forge, 600).orElseThrow());
    }
}
