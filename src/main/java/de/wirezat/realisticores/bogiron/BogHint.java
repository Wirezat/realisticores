package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.worldgen.NoiseRank;
import de.wirezat.realisticores.worldgen.SplitMix64;

/** Decides where bog iron shows on the surface: ochre soil, loose pieces and iron sheen. */
public final class BogHint {
    private static final long SOIL_SALT = 0x424F47534F494CL;
    private static final long FRINGE_SALT = 0x424F474652494EL;
    private static final long PIECES_SALT = 0x424F4750494543L;
    private static final long SHEEN_SALT = 0x424F475348454EL;
    private static final long SHORE_SALT = 0x424F4753484F52L;
    private static final double SHEEN_WAVELENGTH = 8.0;

    private final BogIronParams.SurfaceParams params;

    /**
     * Creates the rule.
     *
     * @param params surface settings
     */
    public BogHint(BogIronParams.SurfaceParams params) {
        this.params = params;
    }

    /**
     * Tells whether the top soil over a crust is stained with ochre.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param crustDepth blocks from the surface block to the top of the crust
     * @return true on {@code soilShare} of the columns over a crust 1 block deep, in patches, fewer deeper down
     *         to {@code soilFringe}
     */
    public boolean ochreSoil(long seed, int x, int z, int crustDepth) {
        if (crustDepth < 1 || crustDepth > params.soilFringe()) {
            return false;
        }
        double kept = 1.0 - (crustDepth - 1) / (double) params.soilFringe();
        return NoiseRank.rank(seed ^ SOIL_SALT, x, z, params.soilWavelength()) < params.soilShare()
                && new SplitMix64(SplitMix64.hash(seed ^ FRINGE_SALT, x, z)).nextDouble() < kept;
    }

    /**
     * Counts the loose limonite pieces on a column.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param crustDepth blocks from the surface block to the top of the crust
     * @return 0 to 4 pieces, mostly 0, fewer the deeper the crust
     */
    public int pieces(long seed, int x, int z, int crustDepth) {
        if (crustDepth > params.looseMaxDepth()) {
            return 0;
        }
        SplitMix64 random = new SplitMix64(SplitMix64.hash(seed ^ PIECES_SALT, x, z));
        if (random.nextDouble() >= params.looseDensity() * (1.0 - crustDepth / (params.looseMaxDepth() + 1.0))) {
            return 0;
        }
        double roll = random.nextDouble();
        return roll < 0.7 ? 1 : roll < 0.9 ? 2 : roll < 0.97 ? 3 : 4;
    }

    /**
     * Tells whether iron sheen floats on the water over an ore column.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return true in connected patches covering {@code sheenDensity} of the columns
     */
    public boolean sheen(long seed, int x, int z) {
        return NoiseRank.rank(seed ^ SHEEN_SALT, x, z, SHEEN_WAVELENGTH) < params.sheenDensity();
    }

    /**
     * Tells whether a shore column next to lake ore gets a loose piece.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return true with chance {@code shoreDensity}
     */
    public boolean shorePieces(long seed, int x, int z) {
        return new SplitMix64(SplitMix64.hash(seed ^ SHORE_SALT, x, z)).nextDouble() < params.shoreDensity();
    }
}
