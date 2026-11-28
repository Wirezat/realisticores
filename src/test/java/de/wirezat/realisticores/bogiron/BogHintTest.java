package de.wirezat.realisticores.bogiron;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.function.IntPredicate;
import org.junit.jupiter.api.Test;

class BogHintTest {
    private static final BogHint HINT = new BogHint(BogIronParams.defaults().surface());
    private static final long SEED = 7L;
    private static final int SAMPLES = 40000;

    private static double share(IntPredicate hit) {
        int hits = 0;
        for (int i = 0; i < SAMPLES; i++) {
            if (hit.test(i)) {
                hits++;
            }
        }
        return (double) hits / SAMPLES;
    }

    @Test
    void noHintsBelowTwoBlocks() {
        assertEquals(0.0, share(i -> HINT.ochreSoil(SEED, i % 200, i / 200, 3)));
        assertEquals(0.0, share(i -> HINT.pieces(SEED, i % 200, i / 200, 3) > 0));
    }

    @Test
    void piecesThinOutWithDepth() {
        double one = share(i -> HINT.pieces(SEED, i % 200, i / 200, 1) > 0);
        double two = share(i -> HINT.pieces(SEED, i % 200, i / 200, 2) > 0);
        assertTrue(one > two && two > 0.0, one + " " + two);
    }

    @Test
    void piecesReachFour() {
        assertTrue(share(i -> HINT.pieces(SEED, i % 200, i / 200, 0) == 4) > 0.0);
    }

    @Test
    void sheenShareMatchesConfig() {
        assertEquals(0.3, share(i -> HINT.sheen(SEED, (i % 200) * 37, (i / 200) * 41)), 0.05);
    }

    @Test
    void ochreShareMatchesConfig() {
        assertEquals(0.5, share(i -> HINT.ochreSoil(SEED, (i % 200) * 37, (i / 200) * 41, 1)), 0.06);
    }
}
