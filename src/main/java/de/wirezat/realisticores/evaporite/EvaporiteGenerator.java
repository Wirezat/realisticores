package de.wirezat.realisticores.evaporite;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.worldgen.Cells;
import de.wirezat.realisticores.worldgen.Fault;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

/** Derives the evaporite basins deterministically from the world seed, only where a cell has a dry sample. */
public final class EvaporiteGenerator {
    public static final TagKey<Biome> DRY_BIOMES = TagKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "evaporite_biomes"));

    private static final long SALT = 0x4556415042415349L;
    private static final int CACHE = 4096;
    private static final int SKY = 100;
    private static final int DOME_SALT = 3;
    private static final int FAULT_SALT = 4;
    private static final double FAULT_SPREAD = 0.6;

    private record CellKey(long seed, int cellX, int cellZ) {
    }

    private final EvaporiteParams params;
    private final Memo<CellKey, Optional<Evaporite>> cells = new Memo<>(CACHE);

    /**
     * Creates a generator with its own cell cache.
     *
     * @param params generation settings
     */
    public EvaporiteGenerator(EvaporiteParams params) {
        this.params = params;
    }

    /**
     * Tells whether a biome is dry enough for evaporites.
     *
     * @param biome the biome
     * @return true for biomes in the tag {@code realisticores:evaporite_biomes}
     */
    public static boolean dry(Holder<Biome> biome) {
        return biome.is(DRY_BIOMES);
    }

    /**
     * Tells whether the surface biome of a column is dry, read above the terrain so cave biomes do not count.
     *
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return true in a biome of the evaporite tag
     */
    public static boolean dryAt(TerrainProbe probe, int x, int z) {
        return probe.biome(x, probe.seaLevel() + SKY, z).filter(EvaporiteGenerator::dry).isPresent();
    }

    /**
     * Gives the basin of one grid cell, cached per cell.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return the basin, empty if the cell holds none
     */
    public Optional<Evaporite> basinInCell(long seed, TerrainProbe probe, int cellX, int cellZ) {
        return cells.get(new CellKey(seed, cellX, cellZ), key -> build(seed, probe, cellX, cellZ));
    }

    /**
     * Draws the basin of one grid cell. The cell needs one dry point among nine on a 3 x 3 grid; the basin centre
     * sits on one of them, jittered within that point's ninth of the cell, and must itself be dry.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return the basin, empty without a dry point, in high mountains or if the roll fails
     */
    private Optional<Evaporite> build(long seed, TerrainProbe probe, int cellX, int cellZ) {
        EvaporiteParams.CellParams c = params.cells();
        EvaporiteParams.BasinParams b = params.basin();
        SplitMix64 rng = new SplitMix64(SplitMix64.hash(seed ^ SALT, cellX, cellZ));
        double roll = rng.nextDouble();
        double pick = rng.nextDouble();
        double jitterX = rng.nextDouble(-0.5, 0.5);
        double jitterZ = rng.nextDouble(-0.5, 0.5);
        double radius = rng.nextDouble(b.radius().min(), b.radius().max());
        double root = Math.sqrt(rng.nextDouble(b.minAspect(), 1.0));
        double strike = rng.nextDouble() * Math.PI;
        long basinSeed = rng.nextLong();
        if (roll >= c.chance()) {
            return Optional.empty();
        }
        double ninth = c.cellSize() / 3.0;
        List<int[]> dry = new ArrayList<>();
        for (int i = 0; i < 3; i++) {
            for (int k = 0; k < 3; k++) {
                int px = (int) Math.floor((cellX * 3 + i + 0.5) * ninth);
                int pz = (int) Math.floor((cellZ * 3 + k + 0.5) * ninth);
                if (dryAt(probe, px, pz)) {
                    dry.add(new int[] {cellX * 3 + i, cellZ * 3 + k});
                }
            }
        }
        if (dry.isEmpty()) {
            return Optional.empty();
        }
        int[] spot = dry.get((int) (pick * dry.size()));
        int x = (int) Math.floor((spot[0] + 0.5 + jitterX) * ninth);
        int z = (int) Math.floor((spot[1] + 0.5 + jitterZ) * ninth);
        if (!dryAt(probe, x, z)) {
            return Optional.empty();
        }
        double longRadius = radius / root;
        double shortRadius = radius * root;
        EvaporiteSite site = EvaporiteSite.measure(x, z, longRadius, shortRadius, strike, probe, params.relief());
        if (site.mountain(params.relief())) {
            return Optional.empty();
        }
        boolean folded = site.folded(params.relief());
        EvaporiteParams.FoldParams f = params.fold();
        SplitMix64 foldRng = new SplitMix64(basinSeed);
        double amplitude = folded ? f.amplitude().pick(foldRng) : 0.0;
        double wavelength = f.wavelength().pick(foldRng);
        return Optional.of(new Evaporite(x, z, longRadius, shortRadius, strike, basinSeed, site.datum(), folded,
                domes(basinSeed, x, z, longRadius, shortRadius, strike),
                folded ? faults(basinSeed, strike, shortRadius) : List.of(), amplitude, wavelength));
    }

    /**
     * Rolls the salt domes of a basin in its inner part.
     *
     * @param basinSeed seed of the basin
     * @param x basin centre X
     * @param z basin centre Z
     * @param longRadius half length of the long axis
     * @param shortRadius half length of the short axis
     * @param strike direction of the long axis in radians
     * @return the domes
     */
    private List<SaltDome> domes(long basinSeed, int x, int z, double longRadius, double shortRadius,
            double strike) {
        EvaporiteParams.DomeParams d = params.domes();
        SplitMix64 rng = new SplitMix64(SplitMix64.hash(basinSeed, DOME_SALT, 0));
        List<SaltDome> domes = new ArrayList<>();
        for (int i = d.count().pick(rng); i > 0; i--) {
            double angle = rng.nextDouble() * 2.0 * Math.PI;
            double distance = d.reach() * Math.sqrt(rng.nextDouble());
            double along = Math.cos(angle) * distance * longRadius;
            double across = Math.sin(angle) * distance * shortRadius;
            int dx = (int) Math.round(along * Math.cos(strike) - across * Math.sin(strike));
            int dz = (int) Math.round(along * Math.sin(strike) + across * Math.cos(strike));
            domes.add(new SaltDome(x + dx, z + dz, d.diameter().pick(rng) / 2.0, d.topDepth().pick(rng),
                    d.cap().pick(rng), rng.nextDouble() < d.glacierShare()));
        }
        return List.copyOf(domes);
    }

    /**
     * Rolls the faults of a folded basin, along or across its long axis.
     *
     * @param basinSeed seed of the basin
     * @param strike direction of the long axis in radians
     * @param shortRadius half length of the short axis
     * @return the faults relative to the basin centre, each crossing the inner part of the basin
     */
    private List<Fault> faults(long basinSeed, double strike, double shortRadius) {
        SplitMix64 rng = new SplitMix64(SplitMix64.hash(basinSeed, FAULT_SALT, 0));
        List<Fault> faults = new ArrayList<>();
        for (int i = params.emerald().faults().pick(rng); i > 0; i--) {
            double normal = strike + (rng.nextDouble() < 0.5 ? 0.0 : Math.PI / 2.0);
            double distance = rng.nextDouble(-1.0, 1.0) * FAULT_SPREAD * shortRadius;
            faults.add(new Fault(Math.cos(normal), Math.sin(normal), distance, 0.0));
        }
        return List.copyOf(faults);
    }

    /**
     * Gives the farthest any basin reaches from its centre.
     *
     * @return radius in blocks
     */
    public double reach() {
        EvaporiteParams.BasinParams b = params.basin();
        return b.radius().max() / Math.sqrt(b.minAspect()) / (1.0 - b.outlineNoise());
    }

    /**
     * Lists all basins that may touch a block rectangle.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param minX west edge in blocks
     * @param minZ north edge in blocks
     * @param maxX east edge in blocks
     * @param maxZ south edge in blocks
     * @return basins whose widest reach overlaps the rectangle
     */
    public List<Evaporite> basinsNear(long seed, TerrainProbe probe, int minX, int minZ, int maxX, int maxZ) {
        double reach = reach();
        List<Evaporite> result = new ArrayList<>();
        Cells.around(minX, minZ, maxX, maxZ, reach, params.cells().cellSize(), (cellX, cellZ) ->
                basinInCell(seed, probe, cellX, cellZ).ifPresent(e -> {
                    double r = e.longRadius() / (1.0 - params.basin().outlineNoise());
                    if (e.x() + r >= minX && e.x() - r <= maxX && e.z() + r >= minZ && e.z() - r <= maxZ) {
                        result.add(e);
                    }
                }));
        return result;
    }

    /**
     * Finds the nearest basin that passes a test, searching the cells ring by ring.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @param limit search limit in blocks
     * @param test decides which basins count
     * @return the nearest basin that passes, empty if none lies within the limit
     */
    public Optional<Evaporite> nearest(long seed, TerrainProbe probe, int x, int z, int limit,
            Predicate<Evaporite> test) {
        int cell = params.cells().cellSize();
        int originX = Math.floorDiv(x, cell);
        int originZ = Math.floorDiv(z, cell);
        Evaporite best = null;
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
                    Optional<Evaporite> found = basinInCell(seed, probe, cellX, cellZ).filter(test);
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
