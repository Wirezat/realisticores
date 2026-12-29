package de.wirezat.realisticores.laterite;

import de.wirezat.realisticores.ophiolite.Massif;
import de.wirezat.realisticores.ophiolite.MassifGenerator;
import de.wirezat.realisticores.worldgen.CellSearch;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.Optional;
import net.minecraft.core.BlockPos;

/** Searches for bauxite lenses and for nickel laterite over massifs, judged without generated chunks. */
public final class LateriteLocate {
    private static final int STEP = 8;
    private static final int SAMPLE = 4;
    private static final int MIN_SAMPLES = 4;

    private LateriteLocate() {
    }

    /**
     * Walks the edges of square rings around a position until a column lies in a bauxite lens; finds nothing
     * while the bauxite ore is switched off.
     *
     * @param carver the laterite carver with its field and plateau rules
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X of the centre
     * @param z world Z of the centre
     * @param radius search limit in blocks
     * @return the first lens column found, Y has no meaning; empty if none lies within the radius
     */
    public static Optional<BlockPos> bauxite(LateriteCarver carver, long seed, TerrainProbe probe, int x, int z,
            int radius) {
        if (!carver.oreOn("bauxite")) {
            return Optional.empty();
        }
        for (int ring = 0; ring <= radius; ring += STEP) {
            int side = Math.max(1, ring / STEP * 2);
            for (int k = 0; k < side * 4; k++) {
                int edge = k / side;
                int along = -ring + (k % side) * STEP;
                int dx = edge == 0 ? along : edge == 1 ? ring : edge == 2 ? -along : -ring;
                int dz = edge == 0 ? -ring : edge == 1 ? along : edge == 2 ? ring : -along;
                int cx = x + dx;
                int cz = z + dz;
                if (lens(carver, seed, probe, cx, cz)) {
                    return Optional.of(new BlockPos(cx, 0, cz));
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Finds a bauxite lens near a position, not always the nearest one: looks at one area of 128 blocks after the
     * other and only closer where its middle is tropical.
     *
     * @param carver the laterite carver with its field and plateau rules
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X of the centre
     * @param z world Z of the centre
     * @param radius search limit in blocks
     * @return a lens column, Y has no meaning; empty if none was found or the bauxite ore is switched off
     */
    static Optional<BlockPos> bauxiteNearby(LateriteCarver carver, long seed, TerrainProbe probe, int x, int z,
            int radius) {
        if (!carver.oreOn("bauxite")) {
            return Optional.empty();
        }
        int middle = CellSearch.CELL / 2;
        return CellSearch.nearest(x, z, radius,
                (minX, minZ) -> carver.field().present(seed, minX + CellSearch.CELL, minZ + CellSearch.CELL)
                        && Plateau.tropical(probe, minX + CellSearch.CELL, minZ + CellSearch.CELL),
                (minX, minZ) -> carver.plateauAt(seed, probe, minX + middle, minZ + middle)
                        ? CellSearch.scan(minX, minZ, STEP, (cx, cz) -> lens(carver, seed, probe, cx, cz))
                        : Optional.empty());
    }

    /**
     * Tells whether a column lies in a bauxite lens.
     *
     * @param carver the laterite carver with its field and plateau rules
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return true if the profile of the column holds a lens
     */
    private static boolean lens(LateriteCarver carver, long seed, TerrainProbe probe, int x, int z) {
        return carver.field().lensPossible(seed, x, z) && carver.field().profile(seed, x, z,
                carver.column(seed, probe, x, z, 0, false)).filter(Profile::lens).isPresent();
    }

    /**
     * Finds the nearest massif under at least 50 plateau columns.
     *
     * @param carver the laterite carver with its plateau rule
     * @param generator the massif generator
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @param limit search limit in blocks
     * @return centre of the massif, Y has no meaning; empty if none lies within the limit
     */
    public static Optional<BlockPos> nickel(LateriteCarver carver, MassifGenerator generator, long seed,
            TerrainProbe probe, int x, int z, int limit) {
        return generator.nearest(seed, probe, x, z, limit,
                m -> plateauSamples(carver, generator, seed, probe, m) >= MIN_SAMPLES)
                .map(m -> new BlockPos(m.x(), 0, m.z()));
    }

    /**
     * Counts the plateau grid points in the footprint of a massif, each standing for 16 columns, up to the
     * threshold.
     *
     * @param carver the laterite carver with its plateau rule
     * @param generator the massif generator
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param m the massif
     * @return number of plateau grid points found, at most the threshold
     */
    private static int plateauSamples(LateriteCarver carver, MassifGenerator generator, long seed,
            TerrainProbe probe, Massif m) {
        int reach = (int) Math.ceil(generator.shape().reach(m));
        int found = 0;
        for (int gx = Math.floorDiv(m.x() - reach, SAMPLE) * SAMPLE; gx <= m.x() + reach; gx += SAMPLE) {
            for (int gz = Math.floorDiv(m.z() - reach, SAMPLE) * SAMPLE; gz <= m.z() + reach; gz += SAMPLE) {
                if (generator.shape().edge(m, seed, gx, gz) <= 1.0 && carver.field().present(seed, gx, gz)
                        && carver.column(seed, probe, gx, gz, 0, false).factor() > 0.0 && ++found >= MIN_SAMPLES) {
                    return found;
                }
            }
        }
        return found;
    }
}
