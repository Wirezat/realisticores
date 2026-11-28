package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.worldgen.Climate;
import de.wirezat.realisticores.worldgen.IntRange;
import de.wirezat.realisticores.worldgen.ValueNoise;
import java.util.Arrays;
import java.util.Optional;

/** Decides per block column where bog iron crusts and lake ore form; pure, without world access. */
public final class BogField {
    private static final int CDF_SAMPLES = 8192;
    private static final double CDF_SPAN = 256.0;
    private static final double R2_X = 0.7548776662466927;
    private static final double R2_Z = 0.5698402909980532;
    private static final long CRUST_SALT = 0x424F4743525553L;
    private static final long LAKE_SALT = 0x424F474C414B45L;
    private static final long RICH_SALT = 0x424F4752494348L;
    private static final long DEPTH_SALT = 0x424F474445505448L;
    private static final long THICK_SALT = 0x424F47544849434BL;
    private static final long OUTCROP_SALT = 0x424F474F555443L;

    private final BogIronParams params;
    private final double[] noiseValues;

    /**
     * Creates the rule and measures the distribution of the noise once.
     *
     * @param params generation settings
     */
    public BogField(BogIronParams params) {
        this.params = params;
        noiseValues = new double[CDF_SAMPLES];
        for (int i = 0; i < noiseValues.length; i++) {
            noiseValues[i] = ValueNoise.sample2(0L, (i * R2_X % 1.0) * CDF_SPAN, (i * R2_Z % 1.0) * CDF_SPAN);
        }
        Arrays.sort(noiseValues);
    }

    /**
     * Tells whether a column under shallow water in a wet biome counts as marsh land.
     *
     * @param site the column
     * @return true for water of at most {@code marshDepth} blocks in a swamp, mangrove swamp or river
     */
    public boolean marsh(Site site) {
        return site.wetBiome() && site.waterDepth() > 0 && site.waterDepth() <= params.lowland().marshDepth();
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
        if (!land || dry(site) || site.groundY() - site.seaLevel() > rise) {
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
     * @return true for an ore patch under shallow inland water
     */
    public boolean lakeBed(long seed, int x, int z, Site site) {
        BogIronParams.LakeParams lake = params.lake();
        if (dry(site) || site.shore() || marsh(site) || site.waterDepth() < 1
                || site.waterDepth() > lake.maxDepth()) {
            return false;
        }
        return rank(seed ^ LAKE_SALT, x, z, lake.wavelength()) < lake.share() * richness(seed, x, z);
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
    private double rank(long seed, int x, int z, double wavelength) {
        int index = Arrays.binarySearch(noiseValues, ValueNoise.sample2(seed, x, z, wavelength));
        return (double) (index < 0 ? -index - 1 : index) / noiseValues.length;
    }
}
