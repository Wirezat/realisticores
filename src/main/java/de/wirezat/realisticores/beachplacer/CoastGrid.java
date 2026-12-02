package de.wirezat.realisticores.beachplacer;

import de.wirezat.realisticores.worldgen.Memo;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.IntBinaryOperator;

/**
 * Distances to the nearest ocean and beach biome, from biome samples on a fixed grid and blended in between; an ocean
 * counts only where the coarse grid also sees it.
 */
public final class CoastGrid {
    public static final int OTHER = 0;
    public static final int OCEAN = 1;
    public static final int BEACH = 2;

    private static final int CACHE = 1 << 16;
    private static final int COARSE = 16;

    private record Point(long seed, int x, int z) {
    }

    /**
     * Distances of one position to the coast.
     *
     * @param ocean blocks to the nearest ocean biome sample, capped just beyond the reach
     * @param beach blocks to the nearest beach biome sample of the placer tag, capped just beyond the dune reach
     */
    public record Coast(double ocean, double beach) {
    }

    private final BeachPlacerParams.CoastParams params;
    private final Memo<Point, Integer> kinds = new Memo<>(CACHE);
    private final Memo<Point, Coast> points = new Memo<>(CACHE);
    private final double oceanCap;
    private final double beachCap;
    private final double[][] offsets;

    /**
     * Creates a grid with its own caches.
     *
     * @param params coast distance rules
     */
    public CoastGrid(BeachPlacerParams.CoastParams params) {
        this.params = params;
        this.oceanCap = params.reach() + params.grid();
        this.beachCap = params.beachReach() + params.grid();
        int g = params.grid();
        int steps = (int) Math.ceil(oceanCap / g);
        List<double[]> near = new ArrayList<>();
        for (int a = -steps; a <= steps; a++) {
            for (int b = -steps; b <= steps; b++) {
                double dist = Math.hypot(a * g, b * g);
                if (dist < oceanCap) {
                    near.add(new double[] {a * g, b * g, dist});
                }
            }
        }
        near.sort(Comparator.comparingDouble(o -> o[2]));
        this.offsets = near.toArray(new double[0][]);
    }

    /**
     * Gives the coast distances of a column, blended from the four grid points around it.
     *
     * @param seed world seed, part of the cache key
     * @param biomes biome kind ({@link #OCEAN}, {@link #BEACH} or {@link #OTHER}) by X and Z
     * @param x world X
     * @param z world Z
     * @return the distances
     */
    public Coast at(long seed, IntBinaryOperator biomes, int x, int z) {
        int g = params.grid();
        int x0 = Math.floorDiv(x, g) * g;
        int z0 = Math.floorDiv(z, g) * g;
        double tx = (x - x0) / (double) g;
        double tz = (z - z0) / (double) g;
        Coast a = point(seed, biomes, x0, z0);
        Coast b = point(seed, biomes, x0 + g, z0);
        Coast c = point(seed, biomes, x0, z0 + g);
        Coast d = point(seed, biomes, x0 + g, z0 + g);
        return new Coast(blend(a.ocean(), b.ocean(), c.ocean(), d.ocean(), tx, tz),
                blend(a.beach(), b.beach(), c.beach(), d.beach(), tx, tz));
    }

    /**
     * Tells whether any coarse ocean sample lies close enough to an area for a column in it to reach the coast.
     *
     * @param seed world seed, part of the cache key
     * @param biomes biome kind by X and Z
     * @param minX smallest X of the area
     * @param minZ smallest Z of the area
     * @param maxX largest X of the area
     * @param maxZ largest Z of the area
     * @return false only if no column of the area can lie within the reach of the sea
     */
    public boolean nearOcean(long seed, IntBinaryOperator biomes, int minX, int minZ, int maxX, int maxZ) {
        return coarseOcean(seed, biomes, minX - params.grid(), minZ - params.grid(), maxX + params.grid(),
                maxZ + params.grid());
    }

    /**
     * Looks for an ocean on the coarse grid around an area, as far as an ocean can lie and still reach a column.
     *
     * @param seed world seed, part of the cache key
     * @param biomes biome kind by X and Z
     * @param minX smallest X of the area
     * @param minZ smallest Z of the area
     * @param maxX largest X of the area
     * @param maxZ largest Z of the area
     * @return true if a coarse grid point in reach is ocean
     */
    private boolean coarseOcean(long seed, IntBinaryOperator biomes, int minX, int minZ, int maxX, int maxZ) {
        int margin = (int) Math.ceil(oceanCap) + COARSE;
        for (int x = Math.floorDiv(minX - margin, COARSE) * COARSE; x <= maxX + margin; x += COARSE) {
            for (int z = Math.floorDiv(minZ - margin, COARSE) * COARSE; z <= maxZ + margin; z += COARSE) {
                if (kind(seed, biomes, x, z) == OCEAN) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Blends four corner values bilinearly.
     *
     * @param a value at the north-west corner
     * @param b value at the north-east corner
     * @param c value at the south-west corner
     * @param d value at the south-east corner
     * @param tx position between west and east, 0 to 1
     * @param tz position between north and south, 0 to 1
     * @return the blended value
     */
    private static double blend(double a, double b, double c, double d, double tx, double tz) {
        return (a + (b - a) * tx) * (1 - tz) + (c + (d - c) * tx) * tz;
    }

    /**
     * Gives the distances of one grid point to the nearest ocean and beach sample, searching outwards.
     *
     * @param seed world seed, part of the cache key
     * @param biomes biome kind by X and Z
     * @param gx grid point X
     * @param gz grid point Z
     * @return the distances, capped one grid step beyond each reach
     */
    private Coast point(long seed, IntBinaryOperator biomes, int gx, int gz) {
        return points.get(new Point(seed, gx, gz), key -> {
            boolean sea = coarseOcean(seed, biomes, gx, gz, gx, gz);
            double ocean = oceanCap;
            double beach = beachCap;
            for (int n = 0; n < offsets.length && (sea && offsets[n][2] < ocean || offsets[n][2] < beach); n++) {
                double[] o = offsets[n];
                int kind = kind(seed, biomes, gx + (int) o[0], gz + (int) o[1]);
                if (sea && kind == OCEAN && o[2] < ocean) {
                    ocean = o[2];
                } else if (kind == BEACH && o[2] < beach) {
                    beach = o[2];
                }
            }
            return new Coast(Math.min(ocean, oceanCap), Math.min(beach, beachCap));
        });
    }

    /**
     * Gives the cached biome kind of a grid point.
     *
     * @param seed world seed, part of the cache key
     * @param biomes biome kind by X and Z
     * @param x world X
     * @param z world Z
     * @return the biome kind
     */
    private int kind(long seed, IntBinaryOperator biomes, int x, int z) {
        return kinds.get(new Point(seed, x, z), key -> biomes.applyAsInt(x, z));
    }
}
