package de.wirezat.realisticores.laterite;

import de.wirezat.realisticores.worldgen.IntRange;
import de.wirezat.realisticores.worldgen.NoiseRank;
import java.util.Optional;

/** Lays out the weathering profile of a plateau column; pure, without world access. */
public final class LateriteField {
    private static final long CRUST_DEPTH_SALT = 0x4C4154434450L;
    private static final long CRUST_SALT = 0x4C4154435253L;
    private static final long ORE_SALT = 0x4C41544F5245L;
    private static final long MOTTLED_SALT = 0x4C41544D4F54L;
    private static final long SAPROLITE_SALT = 0x4C4154534150L;
    private static final long CLOSED_SALT = 0x4C4154434C4FL;
    private static final long BOWAL_SALT = 0x4C4154424F57L;
    private static final long LENS_SALT = 0x4C41544C454EL;
    private static final long PRESENCE_SALT = 0x4C4154505253L;
    private static final double PRESENCE_WAVELENGTH = 3000.0;

    private final LateriteParams params;

    /**
     * Creates the rule.
     *
     * @param params generation settings
     */
    public LateriteField(LateriteParams params) {
        this.params = params;
    }

    /**
     * Gives the generation settings of the rule.
     *
     * @return the settings
     */
    public LateriteParams params() {
        return params;
    }

    /**
     * Tells from the noise alone whether a column can hold a bauxite lens, before any terrain is read.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return false if no taper factor can bring the column into a lens
     */
    public boolean lensPossible(long seed, int x, int z) {
        LateriteParams.ProfileParams p = params.profile();
        return present(seed, x, z) && NoiseRank.rank(seed ^ LENS_SALT, x, z, p.lensWavelength()) < p.lensShare();
    }

    /**
     * Tells from the noise alone whether a column lies in a patch that carries a profile.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return true everywhere while the presence share is 1
     */
    public boolean present(long seed, int x, int z) {
        double share = params.plateau().presence();
        return share >= 1.0 || NoiseRank.rank(seed ^ PRESENCE_SALT, x, z, PRESENCE_WAVELENGTH) < share;
    }

    /**
     * Lays out the profile of a column, each zone boundary its own wavy surface thinned towards the plateau edge.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param column the column
     * @return the profile, empty under water and off the plateau
     */
    public Optional<Profile> profile(long seed, int x, int z, Column column) {
        if (column.water() || column.factor() <= 0.0 || !present(seed, x, z)) {
            return Optional.empty();
        }
        LateriteParams.ProfileParams p = params.profile();
        LateriteParams.SurfaceParams s = params.surface();
        double factor = column.factor();
        boolean nickel = column.overMassif();
        boolean closed = NoiseRank.rank(seed ^ CLOSED_SALT, x, z, p.closedWavelength()) < p.closedShare();
        boolean bowal = closed && NoiseRank.rank(seed ^ BOWAL_SALT, x, z, s.bowalWavelength()) < s.bowalShare();
        boolean lens = !nickel && NoiseRank.rank(seed ^ LENS_SALT, x, z, p.lensWavelength()) < p.lensShare() * factor;
        int ground = column.groundY();
        int crustDepth = pick(p.crustDepth(), seed ^ CRUST_DEPTH_SALT, x, z);
        int crust = closed ? Math.max(1, thin(pick(p.crust(), seed ^ CRUST_SALT, x, z), factor)) : 0;
        int crustBottom = ground - crustDepth - crust + 1;
        int oreBottom = crustBottom - 1 - thin(pick(p.ore(), seed ^ ORE_SALT, x, z), factor);
        int mottledBottom = nickel ? oreBottom : oreBottom - thin(pick(p.mottled(), seed ^ MOTTLED_SALT, x, z), factor);
        int saproliteBottom = mottledBottom - thin(pick(p.saprolite(), seed ^ SAPROLITE_SALT, x, z), factor);
        return Optional.of(new Profile(bowal ? ground : ground - crustDepth, crustBottom, oreBottom, mottledBottom,
                saproliteBottom, closed, bowal, lens, nickel));
    }

    /**
     * Thins a thickness towards the plateau edge.
     *
     * @param thickness full thickness in blocks
     * @param factor taper factor
     * @return the thickness times the factor, rounded down
     */
    private static int thin(int thickness, double factor) {
        return (int) Math.floor(thickness * factor);
    }

    /**
     * Picks a whole number from a range by smooth noise, so neighbouring columns mostly agree.
     *
     * @param range the range
     * @param seed noise seed
     * @param x world X
     * @param z world Z
     * @return value in the range
     */
    private int pick(IntRange range, long seed, int x, int z) {
        int span = range.max() - range.min() + 1;
        return range.clamp(range.min() + (int) (NoiseRank.rank(seed, x, z, params.profile().wavelength()) * span));
    }
}
