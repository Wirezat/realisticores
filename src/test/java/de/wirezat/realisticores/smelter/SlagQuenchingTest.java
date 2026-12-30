package de.wirezat.realisticores.smelter;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModItems;
import net.minecraft.core.cauldron.CauldronInteraction;
import org.junit.jupiter.api.Test;

class SlagQuenchingTest {
    @Test
    void onlyWaterCauldronsQuenchSlag() {
        assertTrue(CauldronInteraction.WATER.map().containsKey(ModItems.SLAG.get()));
        assertFalse(CauldronInteraction.LAVA.map().containsKey(ModItems.SLAG.get()));
        assertFalse(CauldronInteraction.EMPTY.map().containsKey(ModItems.SLAG.get()));
    }
}
