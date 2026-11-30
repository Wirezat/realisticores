package de.wirezat.realisticores.veins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.greisen.DomeGrade;
import de.wirezat.realisticores.indicator.TrailSource;
import de.wirezat.realisticores.worldgen.Climate;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import org.junit.jupiter.api.Test;

class DistrictGeneratorTest {
    private static final int AREA = 200_000;

    static TerrainProbe flat(int height) {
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

    private record Anchor(int x, int z) implements TrailSource {
        @Override
        public double outcrop() {
            return 0.0;
        }
    }

    private static final DistrictGenerator.Porphyries NONE = (seed, probe, minX, minZ, maxX, maxZ) -> List.of();

    private static List<District> districts(int height) {
        return new DistrictGenerator(VeinParams.defaults(), NONE).districtsNear(7L, flat(height), 0, 0, AREA, AREA);
    }

    @Test
    void sameSeedSameDistricts() {
        assertEquals(districts(100), districts(100));
    }

    @Test
    void noDistrictBelowMinHeight() {
        assertTrue(districts(60).isEmpty());
    }

    @Test
    void districtsPerHundredSquareKilometres() {
        double per100 = districts(100).size() / ((double) AREA * AREA / 1e8);
        assertTrue(per100 >= 20.0 && per100 <= 24.0, Double.toString(per100));
    }

    @Test
    void someGroupsSitNearPorphyry() {
        int cell = VeinParams.defaults().cellSize();
        DistrictGenerator.Porphyries everyCell = (seed, probe, minX, minZ, maxX, maxZ) -> List.of(
                new Anchor(Math.floorDiv(minX, cell) * cell + cell / 2, Math.floorDiv(minZ, cell) * cell + cell / 2));
        DistrictGenerator generator = new DistrictGenerator(VeinParams.defaults(), everyCell);
        int groups = 0;
        for (int cx = 0; cx < 40; cx++) {
            for (int cz = 0; cz < 40; cz++) {
                List<District> group = generator.districtsAt(7L, flat(100), cx, cz);
                if (group.isEmpty()) {
                    continue;
                }
                groups++;
                double distance = Math.hypot(group.get(0).x() - (cx * cell + cell / 2),
                        group.get(0).z() - (cz * cell + cell / 2));
                assertTrue(distance >= 299 && distance <= 601, Double.toString(distance));
            }
        }
        assertTrue(groups > 500, Integer.toString(groups));
    }

    @Test
    void placersFollowTheGrade() {
        District rich = new District(0, 0, 100, 70, 0.0, DomeGrade.RICH, 1L);
        assertEquals(DomeGrade.RICH, rich.placerFactor("gold"));
        assertEquals(1.0, rich.placerFactor("cinnabar"));
    }
}
