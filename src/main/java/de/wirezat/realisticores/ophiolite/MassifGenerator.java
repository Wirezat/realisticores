package de.wirezat.realisticores.ophiolite;

import de.wirezat.realisticores.worldgen.Cells;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;

/** Derives the ophiolite massifs deterministically from the world seed, denser where a cell centre is tropical. */
public final class MassifGenerator {
    private static final long SALT = 0x4F5048494F4C4954L;
    private static final int CACHE = 4096;
    private static final int SKY = 100;

    private record CellKey(long seed, int cellX, int cellZ) {
    }

    private final OphioliteParams params;
    private final MassifShape shape;
    private final Memo<CellKey, Optional<Massif>> cells = new Memo<>(CACHE);

    /**
     * Creates a generator with its own cell cache.
     *
     * @param params generation settings
     */
    public MassifGenerator(OphioliteParams params) {
        this.params = params;
        this.shape = new MassifShape(params);
    }

    /**
     * Gives the shape rule of the massifs.
     *
     * @return the shape rule
     */
    public MassifShape shape() {
        return shape;
    }

    /**
     * Tells whether a biome counts as tropical.
     *
     * @param biome the biome
     * @return true for savannas and jungles
     */
    public static boolean tropical(Holder<Biome> biome) {
        return biome.is(BiomeTags.IS_SAVANNA) || biome.is(BiomeTags.IS_JUNGLE);
    }

    /**
     * Builds the massif of one grid cell, cached per cell.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return the massif, empty if the cell holds none
     */
    public Optional<Massif> massifInCell(long seed, TerrainProbe probe, int cellX, int cellZ) {
        return cells.get(new CellKey(seed, cellX, cellZ), key -> build(seed, probe, cellX, cellZ));
    }

    /**
     * Draws the massif of one grid cell. A cell counts as tropical if one of nine points on a 3 x 3 grid lies in a
     * savanna or jungle; its massif then sits on one of those points, jittered within that point's ninth of the cell.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return the massif, empty if the roll fails, the centre lies under an ocean or the cell holds none
     */
    private Optional<Massif> build(long seed, TerrainProbe probe, int cellX, int cellZ) {
        OphioliteParams.CellParams c = params.cells();
        OphioliteParams.BodyParams b = params.body();
        SplitMix64 rng = new SplitMix64(SplitMix64.hash(seed ^ SALT, cellX, cellZ));
        double roll = rng.nextDouble();
        int x = Cells.center(rng, cellX, c.cellSize(), c.jitter());
        int z = Cells.center(rng, cellZ, c.cellSize(), c.jitter());
        double diameter = b.diameter().min() + rng.nextDouble() * (b.diameter().max() - b.diameter().min());
        double stretch = Math.sqrt(1.0 + rng.nextDouble() * (b.elongation() - 1.0));
        double angle = rng.nextDouble() * Math.PI;
        int depth = b.depth().pick(rng);
        double pick = rng.nextDouble();
        double jitterX = rng.nextDouble(-1.0, 1.0) * c.jitter();
        double jitterZ = rng.nextDouble(-1.0, 1.0) * c.jitter();
        if (roll >= Math.max(c.chance(), c.tropicalChance())) {
            return Optional.empty();
        }
        double ninth = c.cellSize() / 3.0;
        List<int[]> tropics = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            for (int k = 0; k < 3; k++) {
                int px = (int) ((cellX * 3 + i + 0.5) * ninth);
                int pz = (int) ((cellZ * 3 + k + 0.5) * ninth);
                if (probe.biome(px, probe.seaLevel() + SKY, pz).filter(MassifGenerator::tropical).isPresent()) {
                    tropics.add(new int[] {px, pz});
                }
            }
        }
        if (!tropics.isEmpty() && roll < c.tropicalChance()) {
            int[] spot = tropics.get((int) (pick * tropics.size()));
            x = (int) (spot[0] + jitterX * ninth);
            z = (int) (spot[1] + jitterZ * ninth);
        } else if (roll >= c.chance() || probe.biome(x, probe.seaLevel() + SKY, z)
                .filter(found -> found.is(BiomeTags.IS_OCEAN)).isPresent()) {
            return Optional.empty();
        }
        return Optional.of(new Massif(x, z, diameter / 2 * stretch, diameter / 2 / stretch, angle, depth));
    }

    /**
     * Gives the farthest any massif reaches from its centre.
     *
     * @return radius in blocks
     */
    public double reach() {
        OphioliteParams.BodyParams b = params.body();
        return b.diameter().max() / 2.0 * Math.sqrt(b.elongation()) * (1.0 + b.edgeNoise());
    }

    /**
     * Lists all massifs that may touch a block rectangle.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param minX west edge in blocks
     * @param minZ north edge in blocks
     * @param maxX east edge in blocks
     * @param maxZ south edge in blocks
     * @return massifs whose widest reach overlaps the rectangle
     */
    public List<Massif> massifsNear(long seed, TerrainProbe probe, int minX, int minZ, int maxX, int maxZ) {
        List<Massif> result = new ArrayList<>();
        Cells.around(minX, minZ, maxX, maxZ, reach(), params.cells().cellSize(), (cellX, cellZ) ->
                massifInCell(seed, probe, cellX, cellZ).ifPresent(m -> {
                    double r = shape.reach(m);
                    if (m.x() + r >= minX && m.x() - r <= maxX && m.z() + r >= minZ && m.z() - r <= maxZ) {
                        result.add(m);
                    }
                }));
        return result;
    }

    /**
     * Finds the massif under a column.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return the massif whose footprint holds the column, empty if none does
     */
    public Optional<Massif> massifAt(long seed, TerrainProbe probe, int x, int z) {
        return massifsNear(seed, probe, x, z, x, z).stream().filter(m -> shape.edge(m, seed, x, z) <= 1.0)
                .findFirst();
    }

    /**
     * Finds the massif whose centre is nearest to a position, searching the cells ring by ring.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @param limit search limit in blocks
     * @return the nearest massif, empty if none lies within the limit
     */
    public Optional<Massif> nearest(long seed, TerrainProbe probe, int x, int z, int limit) {
        return nearest(seed, probe, x, z, limit, m -> true);
    }

    /**
     * Finds the nearest massif that passes a test, searching the cells ring by ring.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @param limit search limit in blocks
     * @param test decides which massifs count
     * @return the nearest massif that passes, empty if none lies within the limit
     */
    public Optional<Massif> nearest(long seed, TerrainProbe probe, int x, int z, int limit, Predicate<Massif> test) {
        int cell = params.cells().cellSize();
        int originX = Math.floorDiv(x, cell);
        int originZ = Math.floorDiv(z, cell);
        Massif best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int ring = 0; ring <= limit / cell + 1; ring++) {
            if (best != null && bestDistance <= (ring - 1) * (double) cell) {
                break;
            }
            for (int cellX = originX - ring; cellX <= originX + ring; cellX++) {
                for (int cellZ = originZ - ring; cellZ <= originZ + ring; cellZ++) {
                    if (Math.max(Math.abs(cellX - originX), Math.abs(cellZ - originZ)) != ring) {
                        continue;
                    }
                    Optional<Massif> found = massifInCell(seed, probe, cellX, cellZ).filter(test);
                    if (found.isPresent() && Math.hypot(found.get().x() - x, found.get().z() - z) < bestDistance) {
                        best = found.get();
                        bestDistance = Math.hypot(best.x() - x, best.z() - z);
                    }
                }
            }
        }
        return bestDistance <= limit ? Optional.ofNullable(best) : Optional.empty();
    }
}
