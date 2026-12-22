package de.wirezat.realisticores.ley;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

class RuniteRegrowthTest {
    @Test
    void depletedRuniteRegrowsRarely() {
        RandomSource random = RandomSource.create(42L);
        int rolls = 100_000;
        int regrown = 0;
        for (int i = 0; i < rolls; i++) {
            if (DepletedRuniteBlock.regrows(random)) {
                regrown++;
            }
        }
        assertEquals(0.005, (double) regrown / rolls, 0.001);
    }
}
