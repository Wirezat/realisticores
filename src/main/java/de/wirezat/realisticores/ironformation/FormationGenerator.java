package de.wirezat.realisticores.ironformation;

import de.wirezat.realisticores.worldgen.Cells;
import de.wirezat.realisticores.worldgen.CratonMask;
import de.wirezat.realisticores.worldgen.Fault;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Derives at most one iron formation per grid cell from the world seed, the cratons and the terrain. */
public final class FormationGenerator {
    private static final long SALT = 0x4952464F524D41L;
    private static final int CACHE_LIMIT = 4096;
    private static final int WORLD_TOP = 320;
    private static final double FAULT_SPREAD = 0.4;

    private final IronFormationParams params;
    private final CratonMask craton;
    private final Memo<CellKey, Optional<Formation>> cells = new Memo<>(CACHE_LIMIT);

    private record CellKey(long seed, int x, int z) {
    }

    /**
     * Creates a generator.
     *
     * @param params formation settings
     * @param craton where old continental crust lies
     */
    public FormationGenerator(IronFormationParams params, CratonMask craton) {
        this.params = params;
        this.craton = craton;
    }

    /**
     * Gives the formation of one grid cell, measuring the terrain on first use.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return the formation, empty off craton, by chance or in too steep terrain
     */
    public Optional<Formation> formationAt(long seed, TerrainProbe probe, int cellX, int cellZ) {
        return cells.get(new CellKey(seed, cellX, cellZ), key -> build(seed, probe, cellX, cellZ));
    }

    /**
     * Rolls a formation and anchors its layer at the mean ground height along its strike line.
     *
     * @return the formation, or empty if the cell holds none
     */
    private Optional<Formation> build(long seed, TerrainProbe probe, int cellX, int cellZ) {
        SplitMix64 rng = new SplitMix64(SplitMix64.hash(seed ^ SALT, cellX, cellZ));
        if (rng.nextDouble() >= params.chance()) {
            return Optional.empty();
        }
        int x = Cells.center(rng, cellX, params.cellSize(), params.jitter());
        int z = Cells.center(rng, cellZ, params.cellSize(), params.jitter());
        if (!craton.contains(seed, x, z)) {
            return Optional.empty();
        }
        double strike = rng.nextDouble() * Math.PI;
        int length = params.length().pick(rng);
        int min = Integer.MAX_VALUE;
        int max = Integer.MIN_VALUE;
        long sum = 0;
        for (int i = 0; i < params.anchorSamples(); i++) {
            double along = length * ((double) i / (params.anchorSamples() - 1) - 0.5);
            int height = probe.terrainHeight(x + (int) Math.round(along * Math.cos(strike)),
                    z + (int) Math.round(along * Math.sin(strike)));
            min = Math.min(min, height);
            max = Math.max(max, height);
            sum += height;
        }
        if (max - min > params.maxRelief()) {
            return Optional.empty();
        }
        double dip = Math.toRadians(params.dip().pick(rng));
        int iron = params.iron().pick(rng);
        int manganese = rng.nextDouble() < params.manganeseChance() ? params.manganese().pick(rng) : 0;
        int footwall = params.footwall().pick(rng);
        int hanging = params.hanging().pick(rng);
        List<Fault> faults = new ArrayList<>();
        for (int i = rng.nextInt(0, params.maxFaults()); i > 0; i--) {
            double distance = rng.nextDouble(-FAULT_SPREAD, FAULT_SPREAD) * length;
            double size = params.faultThrow().pick(rng);
            faults.add(new Fault(Math.cos(strike), Math.sin(strike), distance, rng.nextDouble() < 0.5 ? size : -size));
        }
        int topY = (int) Math.round((double) sum / params.anchorSamples());
        return Optional.of(new Formation(x, z, strike, length, dip, topY, iron, manganese, footwall, hanging,
                List.copyOf(faults), rng.nextLong()));
    }

    /**
     * Gives how far a formation can reach from its centre.
     *
     * @param formation the formation
     * @return largest horizontal distance of any of its blocks from the centre
     */
    public double reach(Formation formation) {
        double downDip = (formation.topY() - params.bottomY() + formation.iron() + formation.footwall())
                / Math.tan(formation.dip());
        return Math.hypot(formation.length() / 2.0, downDip);
    }

    /**
     * Places the pan trail sources along the outcrop belt of a formation.
     *
     * @param formation the formation
     * @return one source every {@code trailSpacing} blocks along the strike line, each covering its stretch
     */
    public List<TrailPoint> trailPoints(Formation formation) {
        int spacing = params.trailSpacing();
        int count = Math.max(1, formation.length() / spacing);
        double cos = Math.cos(formation.strike());
        double sin = Math.sin(formation.strike());
        List<TrailPoint> points = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            double along = (i + 0.5) * formation.length() / count - formation.length() / 2.0;
            points.add(new TrailPoint(formation.x() + (int) Math.round(along * cos),
                    formation.z() + (int) Math.round(along * sin), spacing / 2.0, formation.manganese() > 0));
        }
        return points;
    }

    /**
     * Lists the pan trail sources of the formations that may touch a block rectangle.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param minX west edge in blocks
     * @param minZ north edge in blocks
     * @param maxX east edge in blocks
     * @param maxZ south edge in blocks
     * @return trail sources of those formations
     */
    public List<TrailPoint> trailPointsNear(long seed, TerrainProbe probe, int minX, int minZ, int maxX, int maxZ) {
        return formationsNear(seed, probe, minX, minZ, maxX, maxZ).stream().flatMap(f -> trailPoints(f).stream())
                .toList();
    }

    /**
     * Lists the formations that may touch a block rectangle.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param minX west edge in blocks
     * @param minZ north edge in blocks
     * @param maxX east edge in blocks
     * @param maxZ south edge in blocks
     * @return formations whose reach overlaps the rectangle
     */
    public List<Formation> formationsNear(long seed, TerrainProbe probe, int minX, int minZ, int maxX, int maxZ) {
        double most = Math.hypot(params.length().max() / 2.0,
                (WORLD_TOP - params.bottomY()) / Math.tan(Math.toRadians(params.dip().min())));
        List<Formation> result = new ArrayList<>();
        Cells.around(minX, minZ, maxX, maxZ, most, params.cellSize(), (cellX, cellZ) ->
                formationAt(seed, probe, cellX, cellZ).ifPresent(formation -> {
                    double r = reach(formation);
                    if (formation.x() + r >= minX && formation.x() - r <= maxX && formation.z() + r >= minZ
                            && formation.z() - r <= maxZ) {
                        result.add(formation);
                    }
                }));
        return result;
    }

    /**
     * Finds the formation whose belt centre is nearest to a position, searching the cells ring by ring.
     *
     * @param seed world seed
     * @param probe reader for the original terrain
     * @param x world X
     * @param z world Z
     * @param limit search limit in blocks
     * @return the nearest formation, empty if none lies within the limit
     */
    public Optional<Formation> nearest(long seed, TerrainProbe probe, int x, int z, int limit) {
        int cell = params.cellSize();
        int originX = Math.floorDiv(x, cell);
        int originZ = Math.floorDiv(z, cell);
        Formation best = null;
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
                    Optional<Formation> found = formationAt(seed, probe, cellX, cellZ);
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
