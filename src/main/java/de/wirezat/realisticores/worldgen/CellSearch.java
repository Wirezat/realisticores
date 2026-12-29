package de.wirezat.realisticores.worldgen;

import java.util.Optional;
import net.minecraft.core.BlockPos;

/** Searches outwards in rings of wide areas and in the cells of the likely ones, for finds that need not be nearest. */
public final class CellSearch {
    public static final int AREA = 128;
    public static final int CELL = 64;

    private CellSearch() {
    }

    /** Searches one cell. */
    @FunctionalInterface
    public interface Cell {
        /**
         * Looks for a find in a cell, starting with whatever rules most cells out cheaply.
         *
         * @param minX west edge of the cell in blocks
         * @param minZ north edge of the cell in blocks
         * @return the find, empty if the cell holds none
         */
        Optional<BlockPos> find(int minX, int minZ);
    }

    /** Tests a column, or an area by its north-west corner. */
    @FunctionalInterface
    public interface Column {
        /**
         * Tests one column or area.
         *
         * @param x world X
         * @param z world Z
         * @return true if it passes
         */
        boolean test(int x, int z);
    }

    /**
     * Walks the rings of areas around a position until a cell holds a find.
     *
     * @param x world X
     * @param z world Z
     * @param radius search limit in blocks
     * @param likely tells whether an area is worth a look into its cells
     * @param cell searches one cell
     * @return the find of the first cell that has one, empty if none does within the radius
     */
    public static Optional<BlockPos> nearest(int x, int z, int radius, Column likely, Cell cell) {
        int areaX = Math.floorDiv(x, AREA);
        int areaZ = Math.floorDiv(z, AREA);
        for (int ring = 0; ring <= radius / AREA; ring++) {
            for (int dx = -ring; dx <= ring; dx++) {
                int step = Math.abs(dx) == ring ? 1 : 2 * ring;
                for (int dz = -ring; dz <= ring; dz += step) {
                    int minX = (areaX + dx) * AREA;
                    int minZ = (areaZ + dz) * AREA;
                    if (!likely.test(minX, minZ)) {
                        continue;
                    }
                    for (int i = 0; i < 4; i++) {
                        Optional<BlockPos> found = cell.find(minX + i % 2 * CELL, minZ + i / 2 * CELL);
                        if (found.isPresent()) {
                            return found;
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Tests the columns of a cell on a grid.
     *
     * @param minX west edge of the cell in blocks
     * @param minZ north edge of the cell in blocks
     * @param step distance between tested columns in blocks
     * @param column the test
     * @return the first column that passes, Y has no meaning; empty if none does
     */
    public static Optional<BlockPos> scan(int minX, int minZ, int step, Column column) {
        for (int x = minX; x < minX + CELL; x += step) {
            for (int z = minZ; z < minZ + CELL; z += step) {
                if (column.test(x, z)) {
                    return Optional.of(new BlockPos(x, 0, z));
                }
            }
        }
        return Optional.empty();
    }
}
