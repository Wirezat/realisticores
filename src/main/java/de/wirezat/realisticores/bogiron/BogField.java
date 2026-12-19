package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.worldgen.Climate;
import de.wirezat.realisticores.worldgen.IntRange;
import de.wirezat.realisticores.worldgen.NoiseRank;
import java.util.Optional;

/** Decides per block column where bog iron crusts and lake ore form; pure, without world access. */
public final class BogField {
    private static final long CRUST_SALT = 0x424F4743525553L;
    private static final long RICH_SALT = 0x424F4752494348L;
    private static final long DEPTH_SALT = 0x424F474445505448L;
    private static final long THICK_SALT = 0x424F47544849434BL;
    private static final long OUTCROP_SALT = 0x424F474F555443L;

    private final BogIronParams params;

    /**
     * Creates the rule.
     *
     * @param params generation settings
     */
    public BogField(BogIronParams params) {
        this.params = params;
    }

    /**
     * Tells whether a column under shallow water in a wet biome counts as marsh land.
     *
     * @param site the column
     * @return true for water of at most {@code marshDepth} blocks in a swamp or mangrove swamp
     */
    public boolean marsh(Site site) {
        return site.swamp() && site.waterDepth() > 0 && site.waterDepth() <= params.lowland().marshDepth();
    }

    /**
     * Tells whether a column can hold a crust or lake ore at all, before its biome is read.
     *
     * @param groundY Y of the topmost solid block
     * @param seaLevel sea level of the world
     * @param waterDepth number of water blocks above the ground
     * @return false for dry land higher above sea level than any lowland rise
     */
    public boolean reachable(int groundY, int seaLevel, int waterDepth) {
        BogIronParams.LowlandParams lowland = params.lowland();
        return waterDepth > 0 || groundY - seaLevel <= Math.max(lowland.rise(), lowland.wetRise());
    }

    /**
     * Tells from the noise alone whether a column can hold a crust or lake ore, before any terrain is read.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return false if the patch noise lies above the largest share of crust and lake ore
     */
    public boolean possible(long seed, int x, int z) {
        double share = Math.max(params.crust().share() * Math.max(1.0, params.lowland().wetBonus()),
                params.lake().share());
        return rank(seed ^ CRUST_SALT, x, z, params.crust().wavelength()) < share * richness(seed, x, z);
    }

    /**
     * Finds the crust of a column.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param site the column
     * @return Y range of the crust, {@code min} its bottom and {@code max} its top; empty without crust
     */
    public Optional<IntRange> crust(long seed, int x, int z, Site site) {
        BogIronParams.LowlandParams lowland = params.lowland();
        boolean land = site.waterDepth() == 0 || marsh(site);
        int rise = site.wetBiome() ? lowland.wetRise() : lowland.rise();
        if (!land || dry(site) || site.shore() || site.groundY() - site.seaLevel() > rise) {
            return Optional.empty();
        }
        BogIronParams.CrustParams crust = params.crust();
        double share = crust.share() * richness(seed, x, z) * (site.wetBiome() ? lowland.wetBonus() : 1.0);
        if (rank(seed ^ CRUST_SALT, x, z, crust.wavelength()) >= share) {
            return Optional.empty();
        }
        boolean outcrop = rank(seed ^ OUTCROP_SALT, x, z, crust.depthWavelength()) < crust.outcropShare();
        int top = site.groundY() - (outcrop ? 0 : pick(crust.depth(), seed ^ DEPTH_SALT, x, z));
        return Optional.of(new IntRange(top - pick(crust.thickness(), seed ^ THICK_SALT, x, z) + 1, top));
    }

    /**
     * Tells whether the top block of a lake bed becomes lake ore.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param site the column
     * @return true for an ore patch under shallow inland water; the patches are those of the crust, wider
     *         by the larger share, so a flooded crust patch always holds lake ore
     */
    public boolean lakeBed(long seed, int x, int z, Site site) {
        BogIronParams.LakeParams lake = params.lake();
        if (dry(site) || site.shore() || marsh(site) || site.waterDepth() < 1
                || site.waterDepth() > lake.maxDepth()) {
            return false;
        }
        return rank(seed ^ CRUST_SALT, x, z, params.crust().wavelength()) < lake.share() * richness(seed, x, z);
    }

    /**
     * Tells whether the climate rules out bog iron.
     *
     * @param site the column
     * @return true in dry biomes and oceans
     */
    private static boolean dry(Site site) {
        return site.climate() == Climate.DRY || site.climate() == Climate.OCEAN;
    }

    /**
     * Reads the regional factor on the shares.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return factor between {@code richness.min} and {@code richness.max}, spread evenly
     */
    private double richness(long seed, int x, int z) {
        BogIronParams.RichnessParams rich = params.richness();
        return rich.min() + (rich.max() - rich.min()) * rank(seed ^ RICH_SALT, x, z, rich.wavelength());
    }

    /**
     * Picks a whole number from a range by a smooth noise, so neighbouring columns mostly agree.
     *
     * @param range the range
     * @param seed noise seed
     * @param x world X
     * @param z world Z
     * @return value in the range
     */
    private int pick(IntRange range, long seed, int x, int z) {
        int span = range.max() - range.min() + 1;
        return range.clamp(range.min() + (int) (rank(seed, x, z, params.crust().depthWavelength()) * span));
    }

    /**
     * Turns a noise sample into its rank among all noise values.
     *
     * @param seed noise seed
     * @param x world X
     * @param z world Z
     * @param wavelength feature size in blocks
     * @return share of noise values below the sample, in [0, 1]
     */
    private static double rank(long seed, int x, int z, double wavelength) {
        return NoiseRank.rank(seed, x, z, wavelength);
    }
}
