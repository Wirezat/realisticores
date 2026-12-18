package de.wirezat.realisticores.saltpan;

import de.wirezat.realisticores.evaporite.EvaporiteGenerator;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.NoiseRank;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.ChunkPos;

/** Finds the salt pans on flat dry lowland, their level and the coast near them, with caches shared by all chunks. */
public final class PanArea {
    private static final int CACHE = 1 << 16;
    private static final int SKY = 100;
    private static final int FIELD = 16;
    private static final long PAN_SALT = 0x53414C5450414EL;

    private record Point(long seed, int x, int z) {
    }

    private final SaltPanParams params;
    private final Memo<Point, Integer> heights = new Memo<>(CACHE);
    private final Memo<Point, Boolean> grid = new Memo<>(CACHE);
    private final Memo<Point, Double> factors = new Memo<>(CACHE);
    private final Memo<Point, Integer> levels = new Memo<>(CACHE);
    private final Memo<Point, Boolean> fields = new Memo<>(CACHE);
    private final Memo<Point, Boolean> shores = new Memo<>(CACHE);
    private final Memo<Point, Boolean> coasts = new Memo<>(CACHE);

    /**
     * Creates the rule with empty caches.
     *
     * @param params salt pan settings
     */
    public PanArea(SaltPanParams params) {
        this.params = params;
    }

    /**
     * Tells cheaply whether dry land may lie at a column: one cached biome sample at the middle of each 16 x 16
     * field, checked for the column's field and its eight neighbours.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return false if none of the nine field middles is dry
     */
    public boolean nearDry(long seed, TerrainProbe probe, int x, int z) {
        int fx = Math.floorDiv(x, FIELD);
        int fz = Math.floorDiv(z, FIELD);
        for (int a = -1; a <= 1; a++) {
            for (int b = -1; b <= 1; b++) {
                int mx = (fx + a) * FIELD + FIELD / 2;
                int mz = (fz + b) * FIELD + FIELD / 2;
                if (fields.get(new Point(seed, mx, mz), point -> EvaporiteGenerator.dryAt(probe, mx, mz))) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Gives the pan factor of a column: the lowland factor, interpolated between the four grid points around it,
     * times the patch factor of the column itself.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return 0 outside the pan, rising to 1 at {@code taper} blocks from the nearest grid point outside the lowland
     *         and {@code patchEdge} into the patch
     */
    public double factor(long seed, TerrainProbe probe, int x, int z) {
        if (!nearDry(seed, probe, x, z)) {
            return 0.0;
        }
        int g = params.grid();
        int x0 = Math.floorDiv(x, g) * g;
        int z0 = Math.floorDiv(z, g) * g;
        return patched(seed, x, z, blend(gridFactor(seed, probe, x0, z0), gridFactor(seed, probe, x0 + g, z0),
                gridFactor(seed, probe, x0, z0 + g), gridFactor(seed, probe, x0 + g, z0 + g),
                (x - x0) / (double) g, (z - z0) / (double) g));
    }

    /**
     * Gives the pan factors of all columns of a chunk, reading each grid point around the chunk once.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param chunk the chunk
     * @return the factor of each column as {@link #factor} gives it, index {@code localX * 16 + localZ}
     */
    public double[] factors(long seed, TerrainProbe probe, ChunkPos chunk) {
        double[] factors = new double[256];
        int minX = chunk.getMinBlockX();
        int minZ = chunk.getMinBlockZ();
        if (!nearDry(seed, probe, minX, minZ)) {
            return factors;
        }
        int g = params.grid();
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
        for (int localX = 0; localX < 16; localX++) {
            int x = minX + localX;
            int x0 = Math.floorDiv(x, g) * g;
            int i = (x0 - startX) / g;
            for (int localZ = 0; localZ < 16; localZ++) {
                int z = minZ + localZ;
                int z0 = Math.floorDiv(z, g) * g;
                int k = i * countZ + (z0 - startZ) / g;
                factors[localX * 16 + localZ] = patched(seed, x, z, blend(grid[k], grid[k + countZ], grid[k + 1],
                        grid[k + countZ + 1], (x - x0) / (double) g, (z - z0) / (double) g));
            }
        }
        return factors;
    }

    /**
     * Applies the patch factor of a column to its lowland factor.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param lowland lowland factor interpolated from the grid
     * @return the pan factor, 0 where the lowland factor is not above 0
     */
    private double patched(long seed, int x, int z, double lowland) {
        if (lowland <= 0.0) {
            return 0.0;
        }
        double rank = NoiseRank.rank(seed ^ PAN_SALT, x, z, params.wavelength());
        double patch = (params.share() - rank) / params.patchEdge();
        return lowland * Math.max(0.0, Math.min(1.0, patch));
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
     * Gives the pan level of a column inside the pan: the levels of the pan grid points around it, weighted as in
     * a bilinear interpolation.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return Y of the pan floor, not rounded; only meaningful where {@link #factor} is above 0
     */
    public double level(long seed, TerrainProbe probe, int x, int z) {
        int g = params.grid();
        int x0 = Math.floorDiv(x, g) * g;
        int z0 = Math.floorDiv(z, g) * g;
        double tx = (x - x0) / (double) g;
        double tz = (z - z0) / (double) g;
        double sum = 0.0;
        double weight = 0.0;
        int[][] corners = {{x0, z0}, {x0 + g, z0}, {x0, z0 + g}, {x0 + g, z0 + g}};
        double[] weights = {(1 - tx) * (1 - tz), tx * (1 - tz), (1 - tx) * tz, tx * tz};
        for (int i = 0; i < 4; i++) {
            if (weights[i] > 0.0 && pan(seed, probe, corners[i][0], corners[i][1])) {
                sum += weights[i] * gridLevel(seed, probe, corners[i][0], corners[i][1]);
                weight += weights[i];
            }
        }
        return weight > 0.0 ? sum / weight : probe.seaLevel() + 1;
    }

    /**
     * Tells whether an ocean or beach lies near a column, sampled on a coarse grid around its 16 x 16 field.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return true if a sample within the coast reach of the field middle is an ocean or beach
     */
    public boolean coast(long seed, TerrainProbe probe, int x, int z) {
        int mx = Math.floorDiv(x, FIELD) * FIELD + FIELD / 2;
        int mz = Math.floorDiv(z, FIELD) * FIELD + FIELD / 2;
        return coasts.get(new Point(seed, mx, mz), point -> {
            int c = params.coastGrid();
            int steps = params.coastReach() / c;
            int cx = Math.floorDiv(mx, c) * c;
            int cz = Math.floorDiv(mz, c) * c;
            for (int a = -steps; a <= steps; a++) {
                for (int b = -steps; b <= steps; b++) {
                    int sx = cx + a * c;
                    int sz = cz + b * c;
                    if (Math.hypot(sx - mx, sz - mz) <= params.coastReach() && shore(seed, probe, sx, sz)) {
                        return true;
                    }
                }
            }
            return false;
        });
    }

    /**
     * Tells whether a coast sample is an ocean or beach that is not itself dry, cached.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X of the sample
     * @param z world Z of the sample
     * @return true for oceans and beaches outside the evaporite tag
     */
    private boolean shore(long seed, TerrainProbe probe, int x, int z) {
        return shores.get(new Point(seed, x, z), point -> probe.biome(x, probe.seaLevel() + SKY, z)
                .filter(b -> !EvaporiteGenerator.dry(b) && (b.is(BiomeTags.IS_OCEAN) || b.is(BiomeTags.IS_BEACH)))
                .isPresent());
    }

    /**
     * Tells whether a grid point lies on pan lowland, cached; asks the biome and the patch noise before the terrain.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param gx world X of the grid point
     * @param gz world Z of the grid point
     * @return true if the point is dry, near a pan patch, between sea level - 1 and {@code maxRise} above it and
     *         at most {@code maxDrop} from the four points at {@code reach}
     */
    public boolean pan(long seed, TerrainProbe probe, int gx, int gz) {
        return grid.get(new Point(seed, gx, gz), point -> {
            if (!EvaporiteGenerator.dryAt(probe, gx, gz) || NoiseRank.rank(seed ^ PAN_SALT, gx, gz, params.wavelength())
                    >= params.share() + params.patchMargin()) {
                return false;
            }
            int h = height(seed, probe, gx, gz);
            if (h - probe.seaLevel() > params.maxRise() || h < probe.seaLevel() - 1) {
                return false;
            }
            int r = params.reach();
            return Math.abs(height(seed, probe, gx + r, gz) - h) <= params.maxDrop()
                    && Math.abs(height(seed, probe, gx - r, gz) - h) <= params.maxDrop()
                    && Math.abs(height(seed, probe, gx, gz + r) - h) <= params.maxDrop()
                    && Math.abs(height(seed, probe, gx, gz - r) - h) <= params.maxDrop();
        });
    }

    /**
     * Gives the factor of a grid point, cached.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param gx world X of the grid point
     * @param gz world Z of the grid point
     * @return 0 outside the pan, else the distance to the nearest grid point outside it divided by {@code taper},
     *         at most 1
     */
    private double gridFactor(long seed, TerrainProbe probe, int gx, int gz) {
        return factors.get(new Point(seed, gx, gz), point -> {
            if (!pan(seed, probe, gx, gz)) {
                return 0.0;
            }
            int g = params.grid();
            int steps = Math.max(1, (params.taper() + g - 1) / g);
            double nearest = params.taper();
            for (int a = -steps; a <= steps; a++) {
                for (int b = -steps; b <= steps; b++) {
                    double d = Math.hypot(a * g, b * g);
                    if (d < nearest && !pan(seed, probe, gx + a * g, gz + b * g)) {
                        nearest = d;
                    }
                }
            }
            return Math.min(1.0, nearest / params.taper());
        });
    }

    /**
     * Gives the level of a pan grid point, cached: the lowest pan grid point within {@code levelReach}.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param gx world X of a pan grid point
     * @param gz world Z of a pan grid point
     * @return Y of the pan floor there, at least sea level + 1
     */
    private int gridLevel(long seed, TerrainProbe probe, int gx, int gz) {
        return levels.get(new Point(seed, gx, gz), point -> {
            int g = params.grid();
            int steps = params.levelReach() / g;
            int lowest = height(seed, probe, gx, gz);
            for (int a = -steps; a <= steps; a++) {
                for (int b = -steps; b <= steps; b++) {
                    if (Math.hypot(a * g, b * g) <= params.levelReach() && pan(seed, probe, gx + a * g, gz + b * g)) {
                        lowest = Math.min(lowest, height(seed, probe, gx + a * g, gz + b * g));
                    }
                }
            }
            return Math.max(probe.seaLevel() + 1, lowest);
        });
    }

    /**
     * Reads the original terrain height of a column, cached and shared with the flatness grid.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return Y of the top solid block
     */
    public int ground(long seed, TerrainProbe probe, int x, int z) {
        return height(seed, probe, x, z);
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
}
