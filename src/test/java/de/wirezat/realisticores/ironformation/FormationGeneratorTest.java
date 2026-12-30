package de.wirezat.realisticores.ironformation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.worldgen.Climate;
import de.wirezat.realisticores.worldgen.CratonMask;
import de.wirezat.realisticores.worldgen.Fault;
import de.wirezat.realisticores.worldgen.SplitMix64;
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
        TerrainProbe mountains = probe((x, z) -> 64 + (int) Math.floorMod(SplitMix64.hash(1L, x, z), 201L));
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

    private static Formation deep() {
        List<Fault> faults = List.of(new Fault(1.0, 0.0, -400.0, 10.0), new Fault(1.0, 0.0, -300.0, 10.0),
                new Fault(1.0, 0.0, -200.0, 10.0));
        return new Formation(0, 0, 0.0, 1000, Math.toRadians(5.0), 80, 20, 8, 8, 16, faults, 1L);
    }

    @Test
    void deepestLayerLiesInsideTheFootprint() {
        Formation formation = deep();
        FormationGenerator generator = new FormationGenerator(IronFormationParams.defaults(), EVERYWHERE);
        for (int x = -400; x <= 400; x += 40) {
            int deepest = 0;
            for (int z = 0; z < 4000; z += 2) {
                for (int y = -64; y <= 80; y++) {
                    if (FormationShape.zoneAt(formation, IronFormationParams.defaults(), x, y, z, 80, SEED)
                            != Zone.HOST) {
                        deepest = z;
                        break;
                    }
                }
            }
            assertTrue(generator.reaches(formation, x, deepest, x, deepest), "x " + x + " z " + deepest);
        }
    }

    @Test
    void chunkFarUpDipIsSkipped() {
        FormationGenerator generator = new FormationGenerator(IronFormationParams.defaults(), EVERYWHERE);
        assertFalse(generator.reaches(deep(), -8, -1500, 8, -1484));
    }

    @Test
    void trailSourcesSitOnTheOutcrop() {
        Formation formation = new Formation(0, 0, 0.0, 1200, Math.toRadians(10.0), 80, 30, 0, 10, 10,
                List.of(new Fault(1.0, 0.0, 0.0, 24.0)), 1L);
        FormationGenerator generator = new FormationGenerator(IronFormationParams.defaults(), EVERYWHERE);
        for (TrailPoint point : generator.trailPoints(formation, probe((x, z) -> 80))) {
            double expected = point.x() > 0 ? 24.0 / Math.tan(formation.dip()) : 0.0;
            assertTrue(Math.abs(point.z() - expected) <= 8.0, point.toString());
        }
    }

    @Test
    void everyTrailPointLeadsBackToItsFormation() {
        FormationGenerator generator = new FormationGenerator(IronFormationParams.defaults(), EVERYWHERE);
        TerrainProbe flat = probe((x, z) -> 80);
        for (Formation formation : present(generator, flat, 200)) {
            for (TrailPoint point : generator.trailPoints(formation, flat)) {
                assertEquals(Optional.of(formation),
                        generator.formationAlong(SEED, flat, point.x(), point.z(), 3000));
            }
        }
    }
}
