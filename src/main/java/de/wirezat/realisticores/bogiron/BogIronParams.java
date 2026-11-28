package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.worldgen.IntRange;

/**
 * Generation settings of bog iron.
 *
 * @param lowland where land counts as wet lowland
 * @param crust share, size and depth of the crust
 * @param lake share and depth of lake ore
 * @param richness regional factor on both shares
 * @param surface hints on the surface and regrowing sheen
 */
public record BogIronParams(LowlandParams lowland, CrustParams crust, LakeParams lake, RichnessParams richness,
        SurfaceParams surface) {
    /**
     * Wet lowland.
     *
     * @param rise blocks above sea level up to which land counts as lowland
     * @param wetRise the same in swamps, mangrove swamps and rivers
     * @param wetBonus factor on the crust share in those biomes
     * @param marshDepth water depth up to which a wet biome still counts as land
     */
    public record LowlandParams(int rise, int wetRise, double wetBonus, int marshDepth) {
    }

    /**
     * The crust.
     *
     * @param share share of the lowland columns with crust
     * @param wavelength size of the crust patches in blocks
     * @param depth blocks from the surface to the top of the crust where it lies under the sod
     * @param outcropShare share of the crust columns where the crust reaches the surface
     * @param depthWavelength size of the patches of equal depth in blocks
     * @param thickness thickness of the crust in blocks
     * @param subsoilDepth thickness of the clay layer below the crust
     */
    public record CrustParams(double share, double wavelength, IntRange depth, double outcropShare,
            double depthWavelength, IntRange thickness, int subsoilDepth) {
    }

    /**
     * Lake ore.
     *
     * @param share share of the shallow lake bed with ore, on the patches of the crust
     * @param maxDepth deepest water that still holds ore
     * @param mudDepth thickness of the lake mud below the ore
     */
    public record LakeParams(double share, int maxDepth, int mudDepth) {
    }

    /**
     * Rich and poor regions.
     *
     * @param min factor in the poorest regions
     * @param max factor in the richest regions
     * @param wavelength size of a region in blocks
     */
    public record RichnessParams(double min, double max, double wavelength) {
    }

    /**
     * Surface hints.
     *
     * @param looseDensity chance of loose pieces on a column right above the crust
     * @param looseMaxDepth deepest crust that still sheds pieces
     * @param soilFringe deepest crust that still stains the soil
     * @param soilShare share of the columns over a shallow crust with stained soil
     * @param soilWavelength size of the stained soil patches in blocks
     * @param sheenDensity share of the ore columns under water with iron sheen
     * @param shoreDensity chance of a piece on a shore column next to lake ore
     * @param sheenRegrowDepth deepest still water over ore on which sheen regrows
     * @param sheenRegrowChance chance per random tick that sheen regrows
     */
    public record SurfaceParams(double looseDensity, int looseMaxDepth, int soilFringe, double soilShare,
            double soilWavelength, double sheenDensity, double shoreDensity, int sheenRegrowDepth,
            double sheenRegrowChance) {
    }

    /**
     * Gives the start values of the design.
     *
     * @return default settings
     */
    public static BogIronParams defaults() {
        return new BogIronParams(new LowlandParams(4, 10, 2.0, 2),
                new CrustParams(0.10, 24.0, new IntRange(1, 2), 0.10, 8.0, new IntRange(1, 2), 2),
                new LakeParams(0.15, 4, 2), new RichnessParams(0.3, 1.7, 512.0),
                new SurfaceParams(0.02, 2, 2, 0.5, 12.0, 0.3, 0.01, 4, 0.02));
    }
}
