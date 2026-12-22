package de.wirezat.realisticores.impact;

import de.wirezat.realisticores.worldgen.Cells;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.SplitMix64;
import java.util.ArrayList;
import java.util.List;

/** Derives one impact crater per grid cell and size class from the world seed. */
public final class ImpactGenerator {
    private static final long SALT = 0x494D50414354L;
    private static final int CACHE = 16384;

    private record CellKey(long seed, ImpactSize size, int cellX, int cellZ) {
    }

    private final ImpactParams params;
    private final Memo<CellKey, Impact> cells = new Memo<>(CACHE);

    /**
     * Creates a generator with its own cache.
     *
     * @param params generation settings
     */
    public ImpactGenerator(ImpactParams params) {
        this.params = params;
    }

    /**
     * Gives the crater of one grid cell, cached per cell.
     *
     * @param seed world seed
     * @param size size class whose grid the cell belongs to
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return the crater of the cell
     */
    public Impact impactAt(long seed, ImpactSize size, int cellX, int cellZ) {
        return cells.get(new CellKey(seed, size, cellX, cellZ), key -> build(seed, size, cellX, cellZ));
    }

    /**
     * Rolls the crater of one grid cell.
     *
     * @param seed world seed
     * @param size size class
     * @param cellX grid cell X index
     * @param cellZ grid cell Z index
     * @return the crater, anywhere in its cell
     */
    private Impact build(long seed, ImpactSize size, int cellX, int cellZ) {
        ImpactParams.SizeParams p = params.of(size);
        SplitMix64 rng = new SplitMix64(SplitMix64.hash(seed ^ SALT ^ size.ordinal(), cellX, cellZ));
        int x = Cells.center(rng, cellX, p.cellSize(), 0.5);
        int z = Cells.center(rng, cellZ, p.cellSize(), 0.5);
        ImpactAngle angle = ImpactAngle.pick(rng.nextDouble());
        double azimuth = rng.nextDouble() * 2.0 * Math.PI;
        return new Impact(x, z, size, angle, azimuth, p.diameter().pick(rng), rng.nextLong());
    }

    /**
     * Lists the craters of both sizes whose centre lies in a square around a position.
     *
     * @param seed world seed
     * @param x world X of the square's centre
     * @param z world Z of the square's centre
     * @param radius half the edge of the square in blocks
     * @return the craters, small ones first
     */
    public List<Impact> near(long seed, int x, int z, int radius) {
        List<Impact> result = new ArrayList<>();
        for (ImpactSize size : ImpactSize.values()) {
            Cells.around(x - radius, z - radius, x + radius, z + radius, 0, params.of(size).cellSize(),
                    (cellX, cellZ) -> {
                        Impact impact = impactAt(seed, size, cellX, cellZ);
                        if (Math.abs(impact.x() - x) <= radius && Math.abs(impact.z() - z) <= radius) {
                            result.add(impact);
                        }
                    });
        }
        return result;
    }
}
