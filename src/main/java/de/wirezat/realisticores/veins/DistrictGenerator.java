package de.wirezat.realisticores.veins;

import de.wirezat.realisticores.greisen.DomeGrade;
import de.wirezat.realisticores.indicator.TrailSource;
import de.wirezat.realisticores.worldgen.Cells;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/** Derives groups of ore vein districts from the world seed, only where the terrain is high. */
public final class DistrictGenerator {
    private static final long SALT = 0x4F52455645494E53L;
    private static final int CACHE_LIMIT = 4096;

    private final VeinParams params;
    private final Porphyries porphyries;
    private final Memo<CellKey, List<District>> cells = new Memo<>(CACHE_LIMIT);

    private record CellKey(long seed, int x, int z) {
    }

    /** Finds porphyry bodies, which some groups of districts sit next to. */
    @FunctionalInterface
    public interface Porphyries {
        /**
         * Lists the porphyry bodies in a rectangle.
         *
         * @param seed world seed
         * @param probe reader for the original terrain
         * @param minX west edge in blocks
         * @param minZ north edge in blocks
         * @param maxX east edge in blocks
         * @param maxZ south edge in blocks
         * @return the bodies, in a fixed order
         */
        List<? extends TrailSource> near(long seed, TerrainProbe probe, int minX, int minZ, int maxX, int maxZ);
    }

    /**
     * Creates a generator.
     *
     * @param params placement settings
     * @param porphyries finder for porphyry bodies
     */
    public DistrictGenerator(VeinParams params, Porphyries porphyries) {
        this.params = params;
        this.porphyries = porphyries;
    }

    /**
     * Gives how far a district and its veins can reach from its centre.
     *
     * @return reach in blocks
     */
    public int reach() {
        return VeinShape.reach(params);
    }

    /**
     * Lists the districts that may reach into a rectangle.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param minX west edge in blocks
     * @param minZ north edge in blocks
     * @param maxX east edge in blocks
     * @param maxZ south edge in blocks
     * @return the districts
     */
    public List<District> districtsNear(long seed, TerrainProbe probe, int minX, int minZ, int maxX, int maxZ) {
        int reach = reach();
        List<District> result = new ArrayList<>();
        Cells.around(minX, minZ, maxX, maxZ, reach + slack(), params.cellSize(), (cellX, cellZ) -> {
            for (District district : districtsAt(seed, probe, cellX, cellZ)) {
                if (district.x() + reach >= minX && district.x() - reach <= maxX && district.z() + reach >= minZ
                        && district.z() - reach <= maxZ) {
                    result.add(district);
                }
            }
        });
        return result;
    }

    /**
     * Finds the district closest to a position.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param x world X
     * @param z world Z
     * @param limit search radius in blocks
     * @return the nearest district, empty if none lies within the limit
     */
    public Optional<District> nearest(long seed, TerrainProbe probe, int x, int z, int limit) {
        int cell = params.cellSize();
        int originX = Math.floorDiv(x, cell);
        int originZ = Math.floorDiv(z, cell);
        int slack = slack();
        District best = null;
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
                    Optional<District> found = districtsAt(seed, probe, cellX, cellZ).stream()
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
     * Gives the districts of one grid cell, measuring the terrain on first use.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return districts of the cell's group, empty if the cell holds none
     */
    public List<District> districtsAt(long seed, TerrainProbe probe, int cellX, int cellZ) {
        return cells.get(new CellKey(seed, cellX, cellZ), key -> group(seed, probe, cellX, cellZ));
    }

    /**
     * Gives how far the districts of a group can lie from its cell.
     *
     * @return slack in blocks
     */
    private int slack() {
        return params.spacing().max() * params.districts().max() + params.porphyryDistance().max();
    }

    /**
     * Builds the group of one cell: the first district near the cell centre, or next to a porphyry body in the
     * cell, each further one at group spacing.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return districts that found high enough ground
     */
    private List<District> group(long seed, TerrainProbe probe, int cellX, int cellZ) {
        SplitMix64 rng = new SplitMix64(SplitMix64.hash(seed ^ SALT, cellX, cellZ));
        if (rng.nextDouble() >= params.chance()) {
            return List.of();
        }
        int cell = params.cellSize();
        int centerX = Cells.center(rng, cellX, cell, params.jitter());
        int centerZ = Cells.center(rng, cellZ, cell, params.jitter());
        double pullAngle = rng.nextDouble() * 2.0 * Math.PI;
        int pull = params.porphyryDistance().pick(rng);
        Optional<? extends TrailSource> body = porphyries.near(seed, probe, cellX * cell, cellZ * cell,
                cellX * cell + cell - 1, cellZ * cell + cell - 1).stream()
                .filter(b -> Math.floorDiv(b.x(), cell) == cellX && Math.floorDiv(b.z(), cell) == cellZ).findFirst();
        if (body.isPresent()) {
            centerX = body.get().x() + (int) Math.round(Math.cos(pullAngle) * pull);
            centerZ = body.get().z() + (int) Math.round(Math.sin(pullAngle) * pull);
        }
        int count = params.districts().pick(rng);
        List<District> districts = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            for (int attempt = 0; attempt < params.placementAttempts(); attempt++) {
                int x = centerX;
                int z = centerZ;
                if (attempt > 0 || i > 0) {
                    District anchor = districts.isEmpty() ? null : districts.get(rng.nextInt(0, districts.size() - 1));
                    double angle = rng.nextDouble() * 2.0 * Math.PI;
                    int distance = params.spacing().pick(rng);
                    x = (anchor == null ? centerX : anchor.x()) + (int) Math.round(Math.cos(angle) * distance);
                    z = (anchor == null ? centerZ : anchor.z()) + (int) Math.round(Math.sin(angle) * distance);
                }
                if (!spaced(districts, x, z)) {
                    continue;
                }
                int height = probe.terrainHeight(x, z);
                if (height >= params.minHeight()) {
                    districts.add(district(rng, x, z, height));
                    break;
                }
            }
        }
        return List.copyOf(districts);
    }

    /**
     * Rolls the size, vein direction and grade of one district.
     *
     * @param rng random stream of the group
     * @param x world X of the centre
     * @param z world Z of the centre
     * @param height terrain height at the centre
     * @return the district
     */
    private District district(SplitMix64 rng, int x, int z, int height) {
        int radius = params.radius().pick(rng);
        double strike = rng.nextDouble() * Math.PI;
        double grade = DomeGrade.roll(rng.nextDouble());
        return new District(x, z, height, radius, strike, grade, rng.nextLong());
    }

    /**
     * Checks the group spacing.
     *
     * @param districts districts placed so far
     * @param x candidate X
     * @param z candidate Z
     * @return true if the candidate keeps the smallest spacing to all of them
     */
    private boolean spaced(List<District> districts, int x, int z) {
        return districts.stream().allMatch(d -> Math.hypot(d.x() - x, d.z() - z) >= params.spacing().min());
    }
}
