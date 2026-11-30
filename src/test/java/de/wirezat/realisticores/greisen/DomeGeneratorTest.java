package de.wirezat.realisticores.greisen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.worldgen.Climate;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import org.junit.jupiter.api.Test;

class DomeGeneratorTest {
    private static final int AREA = 200_000;

    private static TerrainProbe flat(int height) {
        return new TerrainProbe() {
            @Override
            public int terrainHeight(int x, int z) {
                return height;
            }

            @Override
            public Climate climate(int x, int z) {
                return Climate.TEMPERATE;
            }

            @Override
            public boolean hasPrecipitation(int x, int y, int z) {
                return true;
            }

            @Override
            public int seaLevel() {
                return 63;
            }
        };
    }

    private static List<Dome> domes(int height) {
        return new DomeGenerator(GreisenParams.defaults()).domesNear(7L, flat(height), 0, 0, AREA, AREA);
    }

    @Test
    void sameSeedSameDomes() {
        assertEquals(domes(100), domes(100));
    }

    @Test
    void noDomeBelowMinHeight() {
        assertTrue(domes(60).isEmpty());
    }

    @Test
    void skarnAtAFifth() {
        List<Dome> domes = domes(100);
        double share = domes.stream().filter(Dome::skarn).count() / (double) domes.size();
        assertTrue(domes.size() > 2000, Integer.toString(domes.size()));
        assertTrue(share > 0.17 && share < 0.23, Double.toString(share));
    }

    @Test
    void gradeThirdsAverageOne() {
        int n = 30_000;
        double sum = 0.0;
        int barren = 0;
        int rich = 0;
        for (int i = 0; i < n; i++) {
            double grade = DomeGrade.roll((i + 0.5) / n);
            sum += grade;
            barren += grade == DomeGrade.BARREN ? 1 : 0;
            rich += grade == DomeGrade.RICH ? 1 : 0;
        }
        assertEquals(1.0, sum / n, 0.01);
        assertEquals(n / 3, barren, n / 100);
        assertEquals(n / 3, rich, n / 100);
    }
}
