package de.wirezat.realisticores.laterite;

import de.wirezat.realisticores.worldgen.IntRange;

/**
 * Generation settings of the laterite field.
 *
 * @param plateau which columns count as a flat tropical plateau
 * @param profile thickness and patches of the weathering zones
 * @param surface hints on the surface
 */
public record LateriteParams(PlateauParams plateau, ProfileParams profile, SurfaceParams surface) {
    /**
     * The plateau.
     *
     * @param minRise fewest blocks above sea level
     * @param reach distance in blocks to the four columns the height is compared with
     * @param maxDrop largest height difference to them
     * @param taper blocks from the plateau edge after which the profile reaches full thickness
     * @param grid spacing in blocks of the points the plateau is judged on
     * @param presence share of the plateau area that carries a profile, in patches of a few kilometres
     */
    public record PlateauParams(int minRise, int reach, int maxDrop, int taper, int grid, double presence) {
    }

    /**
     * The weathering profile.
     *
     * @param crustDepth blocks of soil above the crust or, in a gap, above the ore zone
     * @param crust thickness of the closed crust
     * @param closedShare share of the profile area with closed crust
     * @param closedWavelength size of the closed crust patches in blocks
     * @param lensShare share of the plateau centre with a bauxite lens, scaled down towards the edge
     * @param lensWavelength size of the bauxite lenses in blocks
     * @param ore thickness of the bauxite or limonite zone
     * @param mottled thickness of the mottled zone
     * @param saprolite thickness of the saprolite
     * @param wavelength size of the waves of the zone boundaries in blocks
     */
    public record ProfileParams(IntRange crustDepth, IntRange crust, double closedShare, double closedWavelength,
            double lensShare, double lensWavelength, IntRange ore, IntRange mottled, IntRange saprolite,
            double wavelength) {
    }

    /**
     * Surface hints.
     *
     * @param bowalShare share of the closed crust columns where the crust reaches the surface
     * @param bowalWavelength size of the bare crust patches in blocks
     * @param looseDensity chance of loose pieces on a column over closed crust
     * @param brokenDensity chance of loose pieces on a column over a gap of broken crust
     * @param looseMaxDepth deepest crust or ore zone that still sheds pieces
     */
    public record SurfaceParams(double bowalShare, double bowalWavelength, double looseDensity, double brokenDensity,
            int looseMaxDepth) {
    }

    /**
     * Gives the start values of the design.
     *
     * @return default settings
     */
    public static LateriteParams defaults() {
        return new LateriteParams(new PlateauParams(13, 8, 3, 12, 8, 1.0),
                new ProfileParams(new IntRange(1, 2), new IntRange(1, 2), 0.6, 24.0, 0.1, 32.0, new IntRange(2, 5),
                        new IntRange(2, 4), new IntRange(3, 6), 16.0),
                new SurfaceParams(0.15, 10.0, 0.02, 0.10, 2));
    }
}
