package de.wirezat.realisticores.laterite;

import de.wirezat.realisticores.ophiolite.MassifGenerator;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import net.minecraft.world.level.ChunkPos;

/** Finds flat high plateaus in savannas and jungles on a coarse grid, with a cache shared by all chunks. */
public final class Plateau {
    private static final int CACHE = 1 << 16;
    private static final int SKY = 100;
    private static final int FIELD = 16;

    private record Point(long seed, int x, int z) {
    }

    private final LateriteParams.PlateauParams params;
    private final Memo<Point, Integer> heights = new Memo<>(CACHE);
    private final Memo<Point, Boolean> flat = new Memo<>(CACHE);
    private final Memo<Point, Double> factors = new Memo<>(CACHE);
    private final Memo<Point, Boolean> fields = new Memo<>(CACHE);

    /**
     * Creates the rule with empty caches.
     *
     * @param params plateau settings
     */
    public Plateau(LateriteParams.PlateauParams params) {
        this.params = params;
    }

    /**
     * Gives the taper factor of a column, interpolated between the four grid points around it.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return 0 off the plateau, rising to 1 at {@code taper} blocks from the nearest grid point that is not flat
     */
    public double factor(long seed, TerrainProbe probe, int x, int z) {
        int g = params.grid();
        int x0 = Math.floorDiv(x, g) * g;
        int z0 = Math.floorDiv(z, g) * g;
        return blend(gridFactor(seed, probe, x0, z0), gridFactor(seed, probe, x0 + g, z0),
                gridFactor(seed, probe, x0, z0 + g), gridFactor(seed, probe, x0 + g, z0 + g),
                (x - x0) / (double) g, (z - z0) / (double) g);
    }

    /**
     * Gives the taper factors of all columns of a chunk, reading each grid point around the chunk once.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param chunk the chunk
     * @return the factor of each column as {@link #factor} gives it, index {@code localX * 16 + localZ}
     */
    public double[] factors(long seed, TerrainProbe probe, ChunkPos chunk) {
        int g = params.grid();
        int minX = chunk.getMinBlockX();
        int minZ = chunk.getMinBlockZ();
        int startX = Math.floorDiv(minX, g) * g;
        int startZ = Math.floorDiv(minZ, g) * g;
        int countX = (minX + 15 - startX) / g + 2;
        int countZ = (minZ + 15 - startZ) / g + 2;
        double[] grid = new double[countX * countZ];
        for (int i = 0; i < countX; i++) {
            for (int j = 0; j < countZ; j++) {
                grid[i * countZ + j] = gridFactor(seed, probe, startX + i * g, startZ + j * g);
            }
        }
        double[] factors = new double[256];
        for (int localX = 0; localX < 16; localX++) {
            int x = minX + localX;
            int x0 = Math.floorDiv(x, g) * g;
            int i = (x0 - startX) / g;
            for (int localZ = 0; localZ < 16; localZ++) {
                int z = minZ + localZ;
                int z0 = Math.floorDiv(z, g) * g;
                int k = i * countZ + (z0 - startZ) / g;
                factors[localX * 16 + localZ] = blend(grid[k], grid[k + countZ], grid[k + 1], grid[k + countZ + 1],
                        (x - x0) / (double) g, (z - z0) / (double) g);
            }
        }
        return factors;
    }

    /**
     * Interpolates between the four grid points around a column.
     *
     * @param northWest factor at the lower X and lower Z corner
     * @param northEast factor at the higher X and lower Z corner
     * @param southWest factor at the lower X and higher Z corner
     * @param southEast factor at the higher X and higher Z corner
     * @param tx position between the lower and higher X, 0 to 1
     * @param tz position between the lower and higher Z, 0 to 1
     * @return the interpolated factor
     */
    private static double blend(double northWest, double northEast, double southWest, double southEast, double tx,
            double tz) {
        return lerp(lerp(northWest, northEast, tx), lerp(southWest, southEast, tx), tz);
    }

    /**
     * Interpolates linearly.
     *
     * @param a value at 0
     * @param b value at 1
     * @param t position between them
     * @return {@code a} at 0, {@code b} at 1
     */
    private static double lerp(double a, double b, double t) {
        return a + (b - a) * t;
    }

    /**
     * Gives the taper factor of a grid point, cached.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param gx world X of the grid point
     * @param gz world Z of the grid point
     * @return 0 if the point is not flat, else the distance to the nearest grid point that is not flat divided by
     *         {@code taper}, at most 1
     */
    private double gridFactor(long seed, TerrainProbe probe, int gx, int gz) {
        return factors.get(new Point(seed, gx, gz), point -> {
            if (!flat(seed, probe, gx, gz)) {
                return 0.0;
            }
            int g = params.grid();
            int steps = Math.max(1, (params.taper() + g - 1) / g);
            double nearest = params.taper();
            for (int a = -steps; a <= steps; a++) {
                for (int b = -steps; b <= steps; b++) {
                    double d = Math.hypot(a * g, b * g);
                    if (d < nearest && !flat(seed, probe, gx + a * g, gz + b * g)) {
                        nearest = d;
                    }
                }
            }
            return Math.min(1.0, nearest / params.taper());
        });
    }

    /**
     * Tells whether a grid point is a flat tropical plateau.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X of the grid point
     * @param z world Z of the grid point
     * @return true when tropical, at least {@code minRise} above sea level and at most {@code maxDrop} from the
     *         four columns at {@code reach}
     */
    private boolean flat(long seed, TerrainProbe probe, int x, int z) {
        return flat.get(new Point(seed, x, z), point -> {
            if (!nearTropics(seed, probe, x, z) || !tropical(probe, x, z)) {
                return false;
            }
            int h = height(seed, probe, x, z);
            if (h - probe.seaLevel() < params.minRise()) {
                return false;
            }
            int r = params.reach();
            return Math.abs(height(seed, probe, x + r, z) - h) <= params.maxDrop()
                    && Math.abs(height(seed, probe, x - r, z) - h) <= params.maxDrop()
                    && Math.abs(height(seed, probe, x, z + r) - h) <= params.maxDrop()
                    && Math.abs(height(seed, probe, x, z - r) - h) <= params.maxDrop();
        });
    }

    /**
     * Tells cheaply whether tropics may lie at a column: one cached biome sample at the middle of each 16 x 16
     * field, checked for the column's field and its eight neighbours.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return false if none of the nine field middles is tropical
     */
    private boolean nearTropics(long seed, TerrainProbe probe, int x, int z) {
        int fx = Math.floorDiv(x, FIELD);
        int fz = Math.floorDiv(z, FIELD);
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                int mx = (fx + a) * FIELD + FIELD / 2;
                int mz = (fz + b) * FIELD + FIELD / 2;
                if (fields.get(new Point(seed, mx, mz), point -> tropical(probe, mx, mz))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Tells whether the surface biome of a column is a savanna or jungle, read above the terrain so cave biomes
     * do not count.
     *
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return true for savannas and jungles
     */
    private static boolean tropical(TerrainProbe probe, int x, int z) {
        return probe.biome(x, probe.seaLevel() + SKY, z).filter(MassifGenerator::tropical).isPresent();
    }

    /**
     * Reads the original terrain height, cached.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return Y of the top solid block
     */
    private int height(long seed, TerrainProbe probe, int x, int z) {
        return heights.get(new Point(seed, x, z), point -> probe.terrainHeight(x, z));
    }
}
