package de.wirezat.realisticores.ironformation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.worldgen.Climate;
import de.wirezat.realisticores.worldgen.CratonMask;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntBinaryOperator;
import org.junit.jupiter.api.Test;

class FormationGeneratorTest {
    private static final long SEED = 4242L;
    private static final CratonMask EVERYWHERE = new CratonMask(8000.0, -2.0);

    private static TerrainProbe probe(IntBinaryOperator height) {
        return new TerrainProbe() {
            @Override
            public int terrainHeight(int x, int z) {
                return height.applyAsInt(x, z);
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

    private static List<Formation> present(FormationGenerator generator, TerrainProbe probe, int cells) {
        List<Formation> found = new ArrayList<>();
        for (int i = 0; i < cells; i++) {
            generator.formationAt(SEED, probe, i, i * 7).ifPresent(found::add);
        }
        return found;
    }

    @Test
    void noFormationOffCraton() {
        FormationGenerator generator = new FormationGenerator(IronFormationParams.defaults(),
                new CratonMask(8000.0, 2.0));
        assertTrue(present(generator, probe((x, z) -> 80), 200).isEmpty());
    }

    @Test
    void mountainousCellIsRejected() {
        FormationGenerator generator = new FormationGenerator(IronFormationParams.defaults(), EVERYWHERE);
        TerrainProbe mountains = probe((x, z) -> 64 + (int) (30 * Math.sin(x / 40.0) + 30 * Math.sin(z / 40.0)));
        assertTrue(present(generator, mountains, 50).isEmpty());
    }

    @Test
    void topFollowsMeanTerrain() {
        FormationGenerator generator = new FormationGenerator(IronFormationParams.defaults(), EVERYWHERE);
        List<Formation> found = present(generator, probe((x, z) -> 80), 40);
        assertFalse(found.isEmpty());
        found.forEach(formation -> assertEquals(80, formation.topY()));
    }

    @Test
    void aboutAThirdCarryManganese() {
        FormationGenerator generator = new FormationGenerator(IronFormationParams.defaults(), EVERYWHERE);
        List<Formation> found = present(generator, probe((x, z) -> 80), 600);
        double share = found.stream().filter(formation -> formation.manganese() > 0).count() / (double) found.size();
        assertTrue(share > 0.25 && share < 0.42, "share " + share);
    }

    @Test
    void nearestSkipsRejectedCells() {
        IronFormationParams params = IronFormationParams.defaults();
        FormationGenerator generator = new FormationGenerator(params, new CratonMask(8000.0, 0.45));
        TerrainProbe flat = probe((x, z) -> 80);
        Optional<Formation> nearest = generator.nearest(SEED, flat, 0, 0, 100000);
        assertTrue(nearest.isPresent());
        Formation formation = nearest.get();
        assertEquals(Optional.of(formation), generator.formationAt(SEED, flat,
                Math.floorDiv(formation.x(), params.cellSize()), Math.floorDiv(formation.z(), params.cellSize())));
    }
}
