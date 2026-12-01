package de.wirezat.realisticores.evaporite;

import de.wirezat.realisticores.worldgen.IntRange;

/**
 * Generation settings of the evaporite basins.
 *
 * @param cells where basins lie
 * @param basin outline and depth of a basin
 * @param relief terrain rules for folded basins and mountains
 * @param layers thickness of the evaporite sequence
 * @param fold folds of a folded basin
 * @param domes salt domes and their cap rock
 * @param emerald emerald veins of a folded basin
 * @param surface outcrops at the surface
 */
public record EvaporiteParams(CellParams cells, BasinParams basin, ReliefParams relief, LayerParams layers,
        FoldParams fold, DomeParams domes, EmeraldParams emerald, SurfaceParams surface) {
    /**
     * The grid of basins.
     *
     * @param cellSize edge of a grid cell in blocks
     * @param chance chance of a basin in a cell with a dry sample point
     */
    public record CellParams(int cellSize, double chance) {
    }

    /**
     * Outline and depth.
     *
     * @param radius geometric mean of both half axes in blocks
     * @param minAspect smallest ratio of the short to the long axis
     * @param outlineNoise largest change of the distance to the rim, as a share
     * @param outlineWavelength size of the bulges of the rim in blocks
     * @param cover blocks from the basin datum down to the top of the sequence
     * @param taperFrom relative distance from the centre where the layers start to thin out
     */
    public record BasinParams(IntRange radius, double minAspect, double outlineNoise, double outlineWavelength,
            IntRange cover, double taperFrom) {
    }

    /**
     * Terrain rules.
     *
     * @param foldedRise blocks a rim point must rise above the datum to count as mountain foot
     * @param foldedPoints rim points that must rise so to make a folded basin
     * @param mountainRelief largest inner relief in blocks; above it there is no basin
     */
    public record ReliefParams(int foldedRise, int foldedPoints, int mountainRelief) {
    }

    /**
     * The evaporite sequence at the basin centre.
     *
     * @param carbonate calcite at the base in blocks
     * @param sulfate anhydrite above it in blocks
     * @param salt rock salt in blocks
     * @param potash sylvite layer on top in blocks
     * @param potashReach relative distance from the centre up to which the potash layer lies
     * @param blackShale black shale over the sequence of a folded basin in blocks
     * @param wavelength size of the waves of the layer boundaries in blocks
     */
    public record LayerParams(IntRange carbonate, IntRange sulfate, IntRange salt, IntRange potash,
            double potashReach, IntRange blackShale, double wavelength) {
    }

    /**
     * Folds.
     *
     * @param amplitude height of the folds in blocks
     * @param wavelength distance between two folds in blocks
     */
    public record FoldParams(IntRange amplitude, IntRange wavelength) {
    }

    /**
     * Salt domes.
     *
     * @param count domes per basin
     * @param diameter width of the head in blocks
     * @param stem width of the stem as a share of the head
     * @param headShare upper share of the dome height over which it widens to the head
     * @param topDepth blocks from the surface down to the head
     * @param cap thickness of the cap rock in blocks
     * @param glacierShare share of domes without cap rock whose salt reaches the surface
     * @param potashStreaks share of the dome salt in sylvite streaks
     * @param reach largest relative distance of a dome from the basin centre
     */
    public record DomeParams(IntRange count, IntRange diameter, double stem, double headShare, IntRange topDepth,
            IntRange cap, double glacierShare, double potashStreaks, double reach) {
    }

    /**
     * Emerald veins.
     *
     * @param faults faults per folded basin
     * @param veinWidth width of a calcite vein in blocks
     */
    public record EmeraldParams(IntRange faults, IntRange veinWidth) {
    }

    /**
     * Outcrops.
     *
     * @param capOutcrop share of the ground over a cap rock just below the surface that turns into gypsum
     */
    public record SurfaceParams(double capOutcrop) {
    }

    /**
     * Gives the start values of the design.
     *
     * @return default settings
     */
    public static EvaporiteParams defaults() {
        return new EvaporiteParams(new CellParams(1000, 1.0),
                new BasinParams(new IntRange(150, 300), 0.6, 0.15, 250.0, new IntRange(30, 45), 0.7),
                new ReliefParams(30, 1, 100),
                new LayerParams(new IntRange(1, 2), new IntRange(2, 4), new IntRange(6, 12), new IntRange(1, 2), 0.5,
                        new IntRange(6, 10), 32.0),
                new FoldParams(new IntRange(4, 8), new IntRange(120, 200)),
                new DomeParams(new IntRange(1, 3), new IntRange(30, 60), 0.7, 0.3, new IntRange(6, 10),
                        new IntRange(4, 6), 0.3, 0.05, 0.6),
                new EmeraldParams(new IntRange(1, 3), new IntRange(1, 2)), new SurfaceParams(0.5));
    }
}
