package de.wirezat.realisticores.greisen;

import de.wirezat.realisticores.worldgen.Cells;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Derives groups of granite domes from the world seed, only where the terrain is high. */
public final class DomeGenerator {
    private static final long SALT = 0x4752454953454E44L;
    private static final int CACHE_LIMIT = 4096;

    private final GreisenParams params;
    private final Memo<CellKey, List<Dome>> cells = new Memo<>(CACHE_LIMIT);

    private record CellKey(long seed, int x, int z) {
    }

    /**
     * Creates a generator.
     *
     * @param params placement settings
     */
    public DomeGenerator(GreisenParams params) {
        this.params = params;
    }

    /**
     * Gives how far a dome and its veins and lens can reach from its axis.
     *
     * @return reach in blocks
     */
    public int reach() {
        return params.radius().max() + GreisenShape.LENS_REACH;
    }

    /**
     * Lists the domes that may reach into a rectangle.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param minX west edge in blocks
     * @param minZ north edge in blocks
     * @param maxX east edge in blocks
     * @param maxZ south edge in blocks
     * @return the domes
     */
    public List<Dome> domesNear(long seed, TerrainProbe probe, int minX, int minZ, int maxX, int maxZ) {
        int reach = reach();
        List<Dome> result = new ArrayList<>();
        Cells.around(minX, minZ, maxX, maxZ, reach + slack(), params.cellSize(), (cellX, cellZ) -> {
            for (Dome dome : domesAt(seed, probe, cellX, cellZ)) {
                if (dome.x() + reach >= minX && dome.x() - reach <= maxX && dome.z() + reach >= minZ
                        && dome.z() - reach <= maxZ) {
                    result.add(dome);
                }
            }
        });
        return result;
    }

    /**
     * Finds the dome closest to a position.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param x world X
     * @param z world Z
     * @param limit search radius in blocks
     * @return the nearest dome, empty if none lies within the limit
     */
    public Optional<Dome> nearest(long seed, TerrainProbe probe, int x, int z, int limit) {
        int cell = params.cellSize();
        int originX = Math.floorDiv(x, cell);
        int originZ = Math.floorDiv(z, cell);
        int slack = slack();
        Dome best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int ring = 0; ring <= (limit + slack) / cell + 1; ring++) {
            if (best != null && bestDistance <= (ring - 1) * (double) cell - slack) {
                break;
            }
            for (int cellX = originX - ring; cellX <= originX + ring; cellX++) {
                for (int cellZ = originZ - ring; cellZ <= originZ + ring; cellZ++) {
                    if (Math.max(Math.abs(cellX - originX), Math.abs(cellZ - originZ)) != ring) {
                        continue;
                    }
                    Optional<Dome> found = domesAt(seed, probe, cellX, cellZ).stream()
                            .min(Comparator.comparingDouble(d -> Math.hypot(d.x() - x, d.z() - z)));
                    if (found.isPresent() && Math.hypot(found.get().x() - x, found.get().z() - z) < bestDistance) {
                        best = found.get();
                        bestDistance = Math.hypot(best.x() - x, best.z() - z);
                    }
                }
            }
        }
        return bestDistance <= limit ? Optional.ofNullable(best) : Optional.empty();
    }

    /**
     * Gives the domes of one grid cell, measuring the terrain on first use.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return domes of the cell's group, empty if the cell holds none
     */
    public List<Dome> domesAt(long seed, TerrainProbe probe, int cellX, int cellZ) {
        return cells.get(new CellKey(seed, cellX, cellZ), key -> group(seed, probe, cellX, cellZ));
    }

    /**
     * Gives how far the domes of a group can lie from its cell.
     *
     * @return slack in blocks
     */
    private int slack() {
        return params.spacing().max() * params.domes().max();
    }

    /**
     * Builds the group of one cell: the first dome near the cell centre, each further one at group spacing.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return domes that found high enough ground
     */
    private List<Dome> group(long seed, TerrainProbe probe, int cellX, int cellZ) {
        SplitMix64 rng = new SplitMix64(SplitMix64.hash(seed ^ SALT, cellX, cellZ));
        if (rng.nextDouble() >= params.chance()) {
            return List.of();
        }
        int centerX = Cells.center(rng, cellX, params.cellSize(), params.jitter());
        int centerZ = Cells.center(rng, cellZ, params.cellSize(), params.jitter());
        int count = params.domes().pick(rng);
        List<Dome> domes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            for (int attempt = 0; attempt < params.placementAttempts(); attempt++) {
                int x = centerX;
                int z = centerZ;
                if (!domes.isEmpty() || attempt > 0 || i > 0) {
                    Dome anchor = domes.isEmpty() ? null : domes.get(rng.nextInt(0, domes.size() - 1));
                    double angle = rng.nextDouble() * 2.0 * Math.PI;
                    int distance = params.spacing().pick(rng);
                    x = (anchor == null ? centerX : anchor.x()) + (int) Math.round(Math.cos(angle) * distance);
                    z = (anchor == null ? centerZ : anchor.z()) + (int) Math.round(Math.sin(angle) * distance);
                }
                if (!spaced(domes, x, z)) {
                    continue;
                }
                int height = probe.terrainHeight(x, z);
                if (height >= params.minHeight()) {
                    domes.add(dome(rng, x, z, height));
                    break;
                }
            }
        }
        return List.copyOf(domes);
    }

    /**
     * Rolls the size, erosion stage, skarn lens, vein direction and grade of one dome.
     *
     * @param rng random stream of the group
     * @param x world X of the axis
     * @param z world Z of the axis
     * @param height terrain height at the axis
     * @return the dome
     */
    private Dome dome(SplitMix64 rng, int x, int z, int height) {
        int radius = params.radius().pick(rng);
        int capRadius = params.capRadius().pick(rng);
        int capThickness = params.capThickness().pick(rng);
        Stage stage = Stage.of(rng.nextDouble());
        boolean skarn = rng.nextDouble() < params.skarnChance();
        double strike = rng.nextDouble() * Math.PI;
        double grade = DomeGrade.roll(rng.nextDouble());
        return new Dome(x, z, radius, height, height - stage.cover(), capRadius, capThickness, stage, skarn, strike,
                grade, rng.nextLong());
    }

    /**
     * Checks the group spacing.
     *
     * @param domes domes placed so far
     * @param x candidate X
     * @param z candidate Z
     * @return true if the candidate keeps the smallest spacing to all of them
     */
    private boolean spaced(List<Dome> domes, int x, int z) {
        return domes.stream().allMatch(d -> Math.hypot(d.x() - x, d.z() - z) >= params.spacing().min());
    }
}
