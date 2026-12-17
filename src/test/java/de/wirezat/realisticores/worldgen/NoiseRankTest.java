package de.wirezat.realisticores.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Arrays;
import java.util.Random;
import org.junit.jupiter.api.Test;

class NoiseRankTest {
    @Test
    void rankIsTheShareOfSamplesBelowTheValue() {
        Random random = new Random(7L);
        double[] sorted = new double[4096];
        for (int i = 0; i < sorted.length; i++) {
            sorted[i] = Math.pow(random.nextDouble(), 3.0) * 2.0 - 1.0;
        }
        Arrays.sort(sorted);
        NoiseRank.Ranks ranks = new NoiseRank.Ranks(sorted);
        for (int i = 0; i < 100_000; i++) {
            double value = i % 10 == 0 ? sorted[random.nextInt(sorted.length)] : random.nextDouble() * 2.4 - 1.2;
            long below = Arrays.stream(sorted).filter(sample -> sample < value).count();
            assertEquals((double) below / sorted.length, ranks.of(value), "value " + value);
        }
    }
}
