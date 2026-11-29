package de.wirezat.realisticores.ironformation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.indicator.Plume;
import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.indicator.PlumePath;
import de.wirezat.realisticores.worldgen.Climate;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.Map;
import org.junit.jupiter.api.Test;

class IronFormationIndicatorsTest {
    private static final PlumeParams PARAMS = IronFormationParams.defaults().plume();
    private static final TerrainProbe SLOPE = new TerrainProbe() {
        @Override
        public int terrainHeight(int x, int z) {
            return 120 - x / 20;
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

    private static Map<String, Double> densities(boolean manganese, int step) {
        PlumePath<TrailPoint> path = Plume.trace(new TrailPoint(0, 0, 150.0, manganese), 0.0, SLOPE, 63, PARAMS);
        return Plume.densities(path, path.xs()[step], path.zs()[step], PARAMS);
    }

    @Test
    void noPyrolusiteWithoutManganese() {
        assertEquals(0.0, densities(false, 1).get("pyrolusite"));
        assertTrue(densities(true, 1).get("pyrolusite") > 0.0);
    }

    @Test
    void pyrolusiteTrailIsShort() {
        Map<String, Double> far = densities(true, 9);
        assertTrue(far.get("pyrolusite") < 0.1 * far.get("magnetite"), far.toString());
    }
}
