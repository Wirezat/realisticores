package de.wirezat.realisticores.ophiolite;

import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.worldgen.DoubleRange;
import de.wirezat.realisticores.worldgen.IntRange;

/**
 * Generation settings of the ophiolite massifs.
 *
 * @param cells where massifs lie
 * @param body size and shape of a massif
 * @param serpentinization where serpentinite replaces peridotite
 * @param surface barren soil over a massif
 * @param pods chromitite lenses in the peridotite core
 * @param plume indicator mineral trail settings of massifs with lenses
 */
public record OphioliteParams(CellParams cells, BodyParams body, SerpentinizationParams serpentinization,
        SurfaceParams surface, PodParams pods, PlumeParams plume) {
    /**
     * The grid of massifs.
     *
     * @param cellSize edge of a grid cell in blocks
     * @param jitter largest offset of a massif centre from its cell centre, as a share of the cell
     * @param chance chance of a massif in a cell whose centre lies outside the tropics
     * @param tropicalChance chance of a massif in a cell whose centre lies in a savanna or jungle
     */
    public record CellParams(int cellSize, double jitter, double chance, double tropicalChance) {
    }

    /**
     * The body.
     *
     * @param diameter geometric mean of both axes in blocks
     * @param elongation largest ratio of the long to the short axis
     * @param depth blocks from the surface to the bottom of the lens at its middle
     * @param edgeNoise largest change of the radius by the frayed rim, as a share of the radius
     * @param edgeWavelength size of the bulges of the rim in blocks
     */
    public record BodyParams(IntRange diameter, double elongation, IntRange depth, double edgeNoise,
            double edgeWavelength) {
    }

    /**
     * Serpentinite.
     *
     * @param rim share of the radius along the rim that is serpentinite
     * @param top blocks below the surface that are serpentinite
     * @param veinShare share of the core in serpentinite bands along joints
     * @param wavelength size of the waves of the boundaries and bands in blocks
     */
    public record SerpentinizationParams(double rim, int top, double veinShare, double wavelength) {
    }

    /**
     * Barren soil.
     *
     * @param barrenShare share of the footprint where grass and dirt turn into coarse dirt
     * @param barrenWavelength size of the barren patches in blocks
     */
    public record SurfaceParams(double barrenShare, double barrenWavelength) {
    }

    /**
     * Chromitite lenses.
     *
     * @param chance chance that a massif holds lenses
     * @param count lenses in such a massif
     * @param length length of a lens in blocks
     * @param thickness thickness of a lens in blocks
     */
    public record PodParams(double chance, IntRange count, DoubleRange length, DoubleRange thickness) {
    }

    /**
     * Gives the start values of the design.
     *
     * @return default settings
     */
    public static OphioliteParams defaults() {
        return new OphioliteParams(new CellParams(1500, 0.3, 0.125, 0.5),
                new BodyParams(new IntRange(60, 150), 2.5, new IntRange(30, 60), 0.15, 12.0),
                new SerpentinizationParams(0.35, 8, 0.10, 10.0), new SurfaceParams(0.5, 6.0),
                new PodParams(0.3, new IntRange(1, 4), new DoubleRange(4.0, 10.0), new DoubleRange(2.0, 4.0)),
                new PlumeParams(32.0, 1200.0, 0.6, 0.05, 20.0, 0.08, 2.5, 0.6, 0.5, 30.0,
                        PlumeParams.indicatorsOf(Ophiolite.ID)));
    }
}
