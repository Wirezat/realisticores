package de.wirezat.realisticores.ore;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class MineralRollTest {
    @Test
    void differentOresRollIndependentlyAtTheSamePosition() {
        int both = 0;
        int first = 0;
        for (int i = 0; i < 100000; i++) {
            int x = i % 317;
            int z = i / 317;
            boolean a = MineralRoll.roll(0L, "diamond", x, 10, z) < 0.2;
            boolean b = MineralRoll.roll(0L, "graphite", x, 10, z) < 0.2;
            if (a) {
                first++;
                if (b) {
                    both++;
                }
            }
        }
        assertEquals(0.2, both / (double) first, 0.03);
    }

    @Test
    void anotherWorldRollsAnotherPatternAtTheSamePosition() {
        int same = 0;
        for (int x = 0; x < 1000; x++) {
            boolean first = MineralRoll.roll(1L, "diamond", x, 10, 0) < 0.2;
            if (first == MineralRoll.roll(2L, "diamond", x, 10, 0) < 0.2) {
                same++;
            }
        }
        assertEquals(0.68, same / 1000.0, 0.05);
    }

    @Test
    void fantasyOreIsRicherNearALine() {
        for (int x = 0; x < 100; x++) {
            double far = MineralRoll.roll(3L, "adamantite", x, 10, 0, (seed, lx, lz) -> false);
            assertEquals(far / 2.0, MineralRoll.roll(3L, "adamantite", x, 10, 0, (seed, lx, lz) -> true));
        }
    }

    @Test
    void realOreIsUnchangedNearALine() {
        for (int x = 0; x < 100; x++) {
            assertEquals(MineralRoll.roll(3L, "diamond", x, 10, 0, (seed, lx, lz) -> false),
                    MineralRoll.roll(3L, "diamond", x, 10, 0, (seed, lx, lz) -> true));
        }
    }

    @Test
    void oreAtTheSourceOfTheLinesIsUnchanged() {
        for (int x = 0; x < 100; x++) {
            assertEquals(MineralRoll.roll(3L, "unobtainium", x, 10, 0, (seed, lx, lz) -> false),
                    MineralRoll.atSource(3L, "unobtainium", x, 10, 0));
        }
    }
}
