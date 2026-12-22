package de.wirezat.realisticores.ley;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.impact.Impact;
import de.wirezat.realisticores.impact.ImpactGenerator;
import de.wirezat.realisticores.impact.ImpactParams;
import de.wirezat.realisticores.impact.ImpactSize;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class LeyLinesTest {
    private static final long SEED = 11L;
    private static final ImpactGenerator CRATERS = new ImpactGenerator(ImpactParams.defaults());

    private static LeyLines lines() {
        return new LeyLines(CRATERS, LeyParams.defaults());
    }

    private static List<Impact> largeCraters(int x, int z, int radius) {
        return CRATERS.near(SEED, x, z, radius).stream().filter(i -> i.size() == ImpactSize.LARGE).toList();
    }

    @Test
    void everyLargeCraterSendsThreeToFiveLines() {
        Map<String, Long> perStart = lines().near(SEED, 0, 0, 0, i -> true).stream()
                .collect(Collectors.groupingBy(l -> l.x0() + "/" + l.z0(), Collectors.counting()));
        assertEquals(largeCraters(0, 0, (int) LeyParams.defaults().length().max()).size(), perStart.size());
        perStart.values().forEach(n -> assertTrue(n >= 3 && n <= 5, "lines " + n));
    }

    @Test
    void linesStartAtTheirCrater() {
        Set<String> centres = largeCraters(0, 0, (int) LeyParams.defaults().length().max()).stream()
                .map(i -> i.x() + "/" + i.z()).collect(Collectors.toSet());
        List<LeyLine> near = lines().near(SEED, 0, 0, 0, i -> true);
        assertTrue(!near.isEmpty());
        for (LeyLine line : near) {
            assertTrue(centres.contains((int) line.x0() + "/" + (int) line.z0()), line.toString());
            double length = Math.hypot(line.x1() - line.x0(), line.z1() - line.z0());
            assertTrue(length >= 6000 && length <= 10000, "length " + length);
        }
    }

    @Test
    void crossingIsANode() {
        LeyLines ley = lines();
        List<LeyLine> near = largeCraters(0, 0, 60_000).stream().flatMap(i -> ley.of(i).stream()).toList();
        double[] crossing = null;
        for (LeyLine a : near) {
            for (LeyLine b : near) {
                if (crossing == null && (a.x0() != b.x0() || a.z0() != b.z0())) {
                    crossing = cross(a, b);
                }
            }
        }
        assertTrue(crossing != null, "no crossing within 60 km");
        double[] at = crossing;
        assertTrue(ley.nodes(SEED, (int) at[0], (int) at[1], 0, i -> true).stream()
                .anyMatch(n -> !n.craterCentre() && Math.hypot(n.x() - at[0], n.z() - at[1]) <= 1.0));
    }

    private static double[] cross(LeyLine a, LeyLine b) {
        double dax = a.x1() - a.x0();
        double daz = a.z1() - a.z0();
        double dbx = b.x1() - b.x0();
        double dbz = b.z1() - b.z0();
        double den = dax * dbz - daz * dbx;
        if (den == 0) {
            return null;
        }
        double t = ((b.x0() - a.x0()) * dbz - (b.z0() - a.z0()) * dbx) / den;
        double u = ((b.x0() - a.x0()) * daz - (b.z0() - a.z0()) * dax) / den;
        return t > 0 && t < 1 && u > 0 && u < 1 ? new double[] {a.x0() + t * dax, a.z0() + t * daz} : null;
    }

    @Test
    void sameLinesFromEveryChunk() {
        Set<LeyLine> here = Set.copyOf(lines().near(SEED, 0, 0, 0, i -> true));
        Set<LeyLine> there = Set.copyOf(lines().near(SEED, 3000, -2000, 0, i -> true));
        Set<LeyLine> shared = there.stream().filter(here::contains).collect(Collectors.toSet());
        assertTrue(shared.size() > 0);
        for (LeyLine line : here) {
            boolean bothSee = there.stream().anyMatch(l -> l.x0() == line.x0() && l.z0() == line.z0());
            assertEquals(bothSee, shared.contains(line), line.toString());
        }
    }

    /** Counts the lines of every large crater, without the land filter the carver applies. */
    @Test
    void lineDensityMatchesThePlan() {
        int half = 200_000;
        double length = 0;
        for (Impact impact : largeCraters(0, 0, half)) {
            for (LeyLine line : lines().of(impact)) {
                length += Math.hypot(line.x1() - line.x0(), line.z1() - line.z0());
            }
        }
        double perKm2 = length / 1000.0 / Math.pow(2.0 * half / 1000.0, 2);
        assertEquals(0.16, perKm2, 0.032);
    }
}
