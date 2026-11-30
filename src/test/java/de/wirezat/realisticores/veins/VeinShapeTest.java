package de.wirezat.realisticores.veins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class VeinShapeTest {
    private static final long SEED = 11L;
    private static final VeinParams PARAMS = VeinParams.defaults();
    private static final VeinShape SHAPE = new VeinShape(PARAMS);
    private static final District DISTRICT = new District(0, 0, 100, 75, 0.4, 1.0, 42L);

    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                BlockTags.BASE_STONE_OVERWORLD, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.STONE),
                        BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.ANDESITE)),
                BlockTags.DIRT, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.GRASS_BLOCK)),
                BlockTags.SAND, List.of(BuiltInRegistries.BLOCK.wrapAsHolder(Blocks.SAND))));
    }

    private record Hit(int x, int y, int z, int surface, VeinShape.Part part) {
    }

    private static int surface(int x, int z) {
        return 100 + (int) Math.round(12 * Math.sin(x / 37.0) * Math.cos(z / 29.0));
    }

    private static List<Hit> scan(VeinShape shape, int step, int minY) {
        List<Hit> hits = new ArrayList<>();
        for (int x = -200; x <= 200; x += step) {
            for (int z = -200; z <= 200; z += step) {
                int ground = surface(x, z);
                VeinShape.Column column = shape.column(DISTRICT, SEED, x, z, ground);
                for (int y = minY; y <= ground; y += step) {
                    int fx = x;
                    int fy = y;
                    int fz = z;
                    shape.partAt(column, x, y, z).ifPresent(part -> hits.add(new Hit(fx, fy, fz, ground, part)));
                }
            }
        }
        return hits;
    }

    private static final List<Hit> HITS = scan(SHAPE, 3, -64);

    private static boolean vein(Hit hit) {
        return hit.part().zone().name().startsWith("VEIN");
    }

    @Test
    void zonesFollowDepthBelowLocalSurface() {
        assertEquals(Zone.VEIN_TOP, VeinShape.veinZone(19));
        assertEquals(Zone.VEIN_BOILING, VeinShape.veinZone(20));
        assertEquals(Zone.VEIN_BOILING, VeinShape.veinZone(59));
        assertEquals(Zone.VEIN_DEEP, VeinShape.veinZone(60));
        List<Hit> veins = HITS.stream().filter(VeinShapeTest::vein).toList();
        assertTrue(veins.size() > 1000, Integer.toString(veins.size()));
        veins.forEach(hit -> assertEquals(VeinShape.veinZone(hit.surface() - hit.y()), hit.part().zone()));
    }

    @Test
    void veinsEndBetweenMinusFiftyAndMinusTwentyFive() {
        for (VeinShape.Vein vein : SHAPE.swarm(DISTRICT, SEED)) {
            assertTrue(vein.bottomY() >= -50 && vein.bottomY() <= -25, Double.toString(vein.bottomY()));
        }
        assertTrue(HITS.stream().filter(VeinShapeTest::vein).allMatch(hit -> hit.y() >= -55));
        assertTrue(HITS.stream().filter(VeinShapeTest::vein).anyMatch(hit -> hit.y() < 0));
    }

    @Test
    void stockworkOnlyNearSurfaceAndWiderUp() {
        VeinShape.Vein open = new VeinShape.Vein(0, 0, 1, 0, 60, 1, 0.2, -40, 0.0, 5L);
        VeinShape.Vein blind = new VeinShape.Vein(0, 0, 1, 0, 60, 1, 0.2, -40, 10.0, 5L);
        int shallow = 0;
        for (int i = 0; i < 4000; i++) {
            int x = i % 50;
            int y = i / 50;
            shallow += VeinShape.stockwork(open, 0, 8.5, x, i * 7, i * 3 % 200, i * 11) ? 1 : 0;
            assertFalse(VeinShape.stockwork(open, 25, 1.0, x, x, y, 0));
            assertFalse(VeinShape.stockwork(open, 20, 6.0, x, x, y, 0));
            assertFalse(VeinShape.stockwork(blind, 0, 1.0, x, x, y, 0));
            assertFalse(VeinShape.stockwork(open, 0, 1.0, 66, 66, y, 0));
            assertFalse(VeinShape.stockwork(open, 24, 0.5, x, x, y, 0));
        }
        assertEquals(0.15, shallow / 4000.0, 0.05);
    }

    @Test
    void crossingVeinsDoNotCutEachOther() {
        VeinShape.Vein open = new VeinShape.Vein(0, 0, 1, 0, 60, 1.5, 0.2, -40, 0.0, 5L);
        VeinShape.Vein ended = new VeinShape.Vein(0, 0, 1, 0, 60, 1.5, 0.2, 200, 0.0, 6L);
        VeinShape.Column alone = new VeinShape.Column(DISTRICT, 100, 300, 30, List.of(open));
        VeinShape.Column both = new VeinShape.Column(DISTRICT, 100, 300, 30, List.of(ended, open));
        int hits = 0;
        for (int y = -30; y < 60; y++) {
            for (int z = -40; z <= 40; z++) {
                Optional<VeinShape.Part> expected = SHAPE.partAt(alone, 10, y, z);
                assertEquals(expected, SHAPE.partAt(both, 10, y, z), y + "/" + z);
                hits += expected.isPresent() ? 1 : 0;
            }
        }
        assertTrue(hits > 50, Integer.toString(hits));
    }

    @Test
    void bleachingFadesOutWithDepth() {
        long shallow = HITS.stream().filter(hit -> hit.part().zone() == Zone.BLEACHED
                && hit.surface() - hit.y() < 10).count();
        long deep = HITS.stream().filter(hit -> hit.part().zone() == Zone.BLEACHED
                && hit.surface() - hit.y() >= 24 && hit.surface() - hit.y() < 30).count();
        assertTrue(deep * 3 < shallow, deep + " vs " + shallow);
    }

    @Test
    void bleachingOnlyNearVeinsAndShallow() {
        List<Hit> bleached = HITS.stream().filter(hit -> hit.part().zone() == Zone.BLEACHED).toList();
        assertFalse(bleached.isEmpty());
        assertTrue(bleached.stream().allMatch(hit -> hit.surface() - hit.y() < 30));
        assertTrue(bleached.stream().anyMatch(hit -> Math.hypot(hit.x(), hit.z())
                > DISTRICT.radius() + VeinShape.ANDESITE_EDGE));
    }

    @Test
    void andesiteUnderTheTerrainWithFrayedEdge() {
        List<Hit> andesite = HITS.stream().filter(hit -> hit.part().zone() == Zone.ANDESITE).toList();
        assertTrue(andesite.stream().allMatch(hit -> hit.surface() - hit.y() >= 0
                && hit.surface() - hit.y() < PARAMS.cover().max()));
        double[] outer = new double[8];
        for (Hit hit : andesite.stream().filter(hit -> hit.surface() - hit.y() < 6).toList()) {
            int sector = (int) ((Math.atan2(hit.z(), hit.x()) + Math.PI) / (2 * Math.PI) * 8) % 8;
            outer[sector] = Math.max(outer[sector], Math.hypot(hit.x(), hit.z()));
        }
        double min = Double.MAX_VALUE;
        double max = 0.0;
        for (double r : outer) {
            min = Math.min(min, r);
            max = Math.max(max, r);
        }
        assertTrue(max - min >= 6.0, min + " to " + max);
        assertTrue(max <= DISTRICT.radius() + VeinShape.ANDESITE_EDGE + 1);
    }

    @Test
    void shapeIsChunkIndependent() {
        VeinShape fresh = new VeinShape(PARAMS);
        for (int i = 0; i < 400; i++) {
            int x = (i * 37) % 300 - 150;
            int z = (i * 53) % 300 - 150;
            int y = (i * 11) % 160 - 50;
            Optional<VeinShape.Part> a = SHAPE.partAt(SHAPE.column(DISTRICT, SEED, x, z, surface(x, z)), x, y, z);
            Optional<VeinShape.Part> b = fresh.partAt(fresh.column(DISTRICT, SEED, x, z, surface(x, z)), x, y, z);
            assertEquals(a, b);
        }
    }

    @Test
    void veinsSpreadRoughlyOneDirection() {
        List<VeinShape.Vein> swarm = SHAPE.swarm(DISTRICT, SEED);
        assertTrue(swarm.size() >= 6 && swarm.size() <= 14);
        for (VeinShape.Vein vein : swarm) {
            double strike = Math.atan2(vein.sin(), vein.cos());
            double off = Math.abs(Math.IEEEremainder(strike - DISTRICT.strike(), Math.PI));
            assertTrue(off <= Math.toRadians(15) + 1e-9, Double.toString(Math.toDegrees(off)));
            double dip = Math.toDegrees(Math.atan(1.0 / Math.abs(vein.slope())));
            assertTrue(dip >= 70 - 1e-9 && dip <= 88 + 1e-9, Double.toString(dip));
        }
    }

    @Test
    void sinterTerraceRadiusTenToTwenty() {
        VeinShape.Field field = SHAPE.field(DISTRICT, SEED);
        assertTrue(field.radius() >= 10 && field.radius() <= 20);
        assertTrue(Math.hypot(field.x() - DISTRICT.x(), field.z() - DISTRICT.z()) <= 30);
        int count = 0;
        for (int x = -80; x <= 80; x++) {
            for (int z = -80; z <= 80; z++) {
                if (SHAPE.surface(DISTRICT, SEED, x, z).sinter()) {
                    count++;
                    assertTrue(Math.hypot(x - field.x(), z - field.z()) <= field.radius() + 4);
                }
            }
        }
        assertTrue(count >= Math.PI * 6 * 6, Integer.toString(count));
    }

    @Test
    void basinsSitInsideTheTerraceAndAreShallow() {
        int water = 0;
        for (int x = -80; x <= 80; x++) {
            for (int z = -80; z <= 80; z++) {
                VeinShape.Surface surface = SHAPE.surface(DISTRICT, SEED, x, z);
                assertTrue(surface.water() >= 0 && surface.water() <= 2);
                if (surface.water() > 0) {
                    water++;
                    for (int dx = -2; dx <= 2; dx++) {
                        for (int dz = -2; dz <= 2; dz++) {
                            assertTrue(SHAPE.surface(DISTRICT, SEED, x + dx, z + dz).sinter());
                        }
                    }
                }
            }
        }
        assertTrue(water > 0);
    }

    @Test
    void everyBasinIsWalledBySinter() {
        for (int x = -80; x <= 80; x++) {
            for (int z = -80; z <= 80; z++) {
                if (SHAPE.surface(DISTRICT, SEED, x, z).water() > 0) {
                    for (int[] d : new int[][] {{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
                        assertTrue(SHAPE.surface(DISTRICT, SEED, x + d[0], z + d[1]).sinter());
                    }
                }
            }
        }
    }

    @Test
    void rimRisesAtMostOneBlock() {
        for (int x = -80; x <= 80; x++) {
            for (int z = -80; z <= 80; z++) {
                VeinShape.Surface surface = SHAPE.surface(DISTRICT, SEED, x, z);
                if (surface.rim()) {
                    assertEquals(0, surface.water());
                    assertTrue(surface.sinter());
                }
            }
        }
    }

    @Test
    void terraceAlsoOnBareStone() {
        assertTrue(VeinShape.sinterHost(Blocks.STONE.defaultBlockState(), 0));
        assertTrue(VeinShape.sinterHost(Blocks.ANDESITE.defaultBlockState(), 1));
        assertFalse(VeinShape.sinterHost(Blocks.STONE.defaultBlockState(), 2));
        assertTrue(VeinShape.sinterHost(Blocks.GRASS_BLOCK.defaultBlockState(), 0));
        assertTrue(VeinShape.sinterHost(Blocks.SAND.defaultBlockState(), 0));
        assertFalse(VeinShape.sinterHost(Blocks.WATER.defaultBlockState(), 0));
        assertFalse(VeinShape.sinterHost(Blocks.OAK_LOG.defaultBlockState(), 0));
    }
}
