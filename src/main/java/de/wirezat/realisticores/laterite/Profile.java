package de.wirezat.realisticores.laterite;

/**
 * The weathering profile of one column as world Y levels.
 *
 * @param crustTop top of the crust; without closed crust the top of the ore zone
 * @param crustBottom bottom of the crust, {@code crustTop + 1} without closed crust
 * @param oreBottom first block below the bauxite or limonite zone
 * @param mottledBottom first block below the mottled zone, equal to {@code oreBottom} over a massif
 * @param saproliteBottom first block below the saprolite
 * @param closed true where the crust is closed
 * @param bowal true where the closed crust reaches the surface
 * @param lens true where the ore zone holds a bauxite lens
 * @param nickel true over a massif: limonite zone and serpentine saprolite instead of bauxite and mottled clay
 */
public record Profile(int crustTop, int crustBottom, int oreBottom, int mottledBottom, int saproliteBottom,
        boolean closed, boolean bowal, boolean lens, boolean nickel) {
}
