package de.wirezat.realisticores.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

class MeltColorTest {
    @Test
    void layerIsTintedLikeInTheDraft() {
        MeltColor copper = new MeltColor(0xEE6F2C, 0x3FE08A);
        assertEquals(0xFFE27E, copper.hot());
        assertEquals(0xF8834A, copper.mix(0x0A141E, 0xFF0000));
        assertEquals(0xFFF69C, copper.mix(0x0A141E, 0x00FF00));
        assertEquals(0x0A141E, copper.mix(0x0A141E, 0x000000));
    }

    @Test
    void unknownItemGlowsOrange() {
        assertEquals(MeltColor.DEFAULT, MeltColor.of(Items.DIRT));
    }
}
