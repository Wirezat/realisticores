package de.wirezat.realisticores.mafic;

import de.wirezat.realisticores.worldgen.Cells;
import de.wirezat.realisticores.worldgen.CratonMask;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import net.minecraft.tags.BiomeTags;

/** Derives at most one mafic intrusion per grid cell from the world seed, the cratons and the biome. */
public final class IntrusionGenerator {
    private static final long SALT = 0x4D41464943494EL;
    private static final int CACHE = 16384;
    private static final int SKY = 100;
    private static final double ANCHOR_RING = 0.7;

    private record CellKey(long seed, int cellX, int cellZ) {
    }

    private final MaficParams params;
    private final CratonMask craton;
    private final Memo<CellKey, Optional<Site>> cells = new Memo<>(CACHE);
    private final Memo<Site, Intrusion> intrusions = new Memo<>(CACHE);

    /**
     * Creates a generator with its own caches.
     *
     * @param params generation settings
     * @param craton where old continental crust lies
     */
    public IntrusionGenerator(MaficParams params, CratonMask craton) {
        this.params = params;
        this.craton = craton;
    }

    /**
     * Gives the site of one grid cell without reading terrain heights, cached per cell.
     *
     * @param seed world seed
     * @param probe reader for the biomes
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return the site, empty by chance, off craton or under an ocean
     */
    public Optional<Site> siteAt(long seed, TerrainProbe probe, int cellX, int cellZ) {
        return cells.get(new CellKey(seed, cellX, cellZ), key -> build(seed, probe, cellX, cellZ));
    }

    /**
     * Rolls the site of one grid cell.
     *
     * @param seed world seed
     * @param probe reader for the biomes
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return the site, or empty if the cell holds none
     */
    private Optional<Site> build(long seed, TerrainProbe probe, int cellX, int cellZ) {
        MaficParams.CellParams c = params.cells();
        MaficParams.BodyParams b = params.body();
        SplitMix64 rng = new SplitMix64(SplitMix64.hash(seed ^ SALT, cellX, cellZ));
        if (rng.nextDouble() >= c.chance()) {
            return Optional.empty();
        }
        int x = Cells.center(rng, cellX, c.cellSize(), c.jitter());
        int z = Cells.center(rng, cellZ, c.cellSize(), c.jitter());
        if (!craton.contains(seed, x, z) || probe.biome(x, probe.seaLevel() + SKY, z)
                .filter(found -> found.is(BiomeTags.IS_OCEAN)).isPresent()) {
            return Optional.empty();
        }
        double radius = b.radius().pick(rng);
        double aspect = b.minAspect() + rng.nextDouble() * (1.0 - b.minAspect());
        return Optional.of(new Site(x, z, radius, aspect, rng.nextDouble() * Math.PI, rng.nextLong()));
    }

    /**
     * Lists the sites that may touch a block rectangle, without reading terrain heights.
     *
     * @param seed world seed
     * @param probe reader for the biomes
     * @param minX west edge in blocks
     * @param minZ north edge in blocks
     * @param maxX east edge in blocks
     * @param maxZ south edge in blocks
     * @return sites whose radius overlaps the rectangle
     */
    public List<Site> sitesNear(long seed, TerrainProbe probe, int minX, int minZ, int maxX, int maxZ) {
        List<Site> result = new ArrayList<>();
        Cells.around(minX, minZ, maxX, maxZ, params.body().radius().max(), params.cells().cellSize(),
                (cellX, cellZ) -> siteAt(seed, probe, cellX, cellZ).ifPresent(s -> {
                    double r = s.radius();
                    if (s.x() + r >= minX && s.x() - r <= maxX && s.z() + r >= minZ && s.z() - r <= maxZ) {
                        result.add(s);
                    }
                }));
        return result;
    }

    /**
     * Sets a site into the terrain: the rim sits on the median of the terrain samples. Cached per site.
     *
     * @param site the site
     * @param probe reader for the original terrain
     * @return the intrusion with its height
     */
    public Intrusion intrusion(Site site, TerrainProbe probe) {
        return intrusions.get(site, key -> {
            MaficParams.BodyParams b = params.body();
            int[] heights = new int[b.anchorSamples()];
            heights[0] = probe.terrainHeight(site.x(), site.z());
            for (int i = 1; i < heights.length; i++) {
                double angle = i / (heights.length - 1.0) * 2.0 * Math.PI;
                heights[i] = probe.terrainHeight(site.x() + (int) Math.round(Math.cos(angle) * site.radius()
                        * ANCHOR_RING), site.z() + (int) Math.round(Math.sin(angle) * site.radius() * ANCHOR_RING));
            }
            Arrays.sort(heights);
            double depth = site.radius() * b.depthShare();
            return new Intrusion(site, depth, heights[heights.length / 2] - b.soil() + depth * b.rimRise());
        });
    }

    /**
     * Finds the site whose centre is nearest to a position, searching the cells ring by ring without reading
     * terrain heights.
     *
     * @param seed world seed
     * @param probe reader for the biomes
     * @param x world X
     * @param z world Z
     * @param limit search limit in blocks
     * @return the nearest site, empty if none lies within the limit
     */
    public Optional<Site> nearest(long seed, TerrainProbe probe, int x, int z, int limit) {
        int cell = params.cells().cellSize();
        int originX = Math.floorDiv(x, cell);
        int originZ = Math.floorDiv(z, cell);
        Site best = null;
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
                    Optional<Site> found = siteAt(seed, probe, cellX, cellZ);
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
