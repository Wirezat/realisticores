package de.wirezat.realisticores.beachplacer;

import de.wirezat.realisticores.worldgen.NoiseRank;
import de.wirezat.realisticores.worldgen.SplitMix64;
import java.util.List;

/** Decides per column whether heavy mineral sand layers lie under a beach and at which depths. */
public final class BeachField {
    private static final long PROVINCE_SALT = 0x4245414348505256L;
    private static final long LENS_SALT = 0x424541434A4C454EL;
    private static final long DEPTH_SALT = 0x4245414348445054L;
    private static final long STORM_SALT = 0x4245414348535452L;
    private static final int[] NONE = new int[0];

    private final BeachPlacerParams params;
    private final List<BeachPlacerParams.Strip> strips;

    /**
     * Creates the field.
     *
     * @param params beach placer settings
     */
    public BeachField(BeachPlacerParams params) {
        this.params = params;
        this.strips = List.of(params.swash(), params.beach(), params.dune());
    }

    /**
     * Gives the settings of the field.
     *
     * @return the settings
     */
    public BeachPlacerParams params() {
        return params;
    }

    /**
     * Tells whether a position lies on a heavy mineral coast.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return true inside a province
     */
    public boolean province(long seed, int x, int z) {
        BeachPlacerParams.LensParams p = params.lens();
        return NoiseRank.rank(seed ^ PROVINCE_SALT, x, z, p.provinceWavelength()) >= 1.0 - p.provinceShare();
    }

    /**
     * Rates a column in the lens field, long along the coast and narrow across it, with the coast distance as the
     * coordinate across.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param d coast distance in blocks
     * @return 0 outside a lens, else 0 to 1 from lens edge to lens core
     */
    public double lens(long seed, int x, int z, double d) {
        BeachPlacerParams.LensParams p = params.lens();
        double r = NoiseRank.rank3(seed ^ LENS_SALT, x, d * p.alongWavelength() / p.acrossWavelength(), z,
                p.alongWavelength());
        return r < 1.0 - p.share() ? 0.0 : (r - (1.0 - p.share())) / p.share();
    }

    /**
     * Finds the strip of a coast distance.
     *
     * @param d coast distance in blocks
     * @return the strip, null beyond the reach
     */
    public BeachPlacerParams.Strip strip(double d) {
        if (d < 0 || d >= params.coast().reach() + 1) {
            return null;
        }
        for (BeachPlacerParams.Strip strip : strips) {
            if (d < strip.to() + 1) {
                return strip;
            }
        }
        return null;
    }

    /**
     * Gives the depths of the heavy mineral sand layers in one column.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param coast coast distances of the column
     * @param rise surface height above sea level
     * @return depths below the surface, 0 = surface block; empty where the column holds no layer
     */
    public int[] layers(long seed, int x, int z, CoastGrid.Coast coast, int rise) {
        double d = coast.ocean();
        BeachPlacerParams.Strip strip = strip(d);
        if (strip == null || coast.beach() > params.coast().beachReach() || !province(seed, x, z)) {
            return NONE;
        }
        double core = lens(seed, x, z, d);
        if (core <= 0.0) {
            return NONE;
        }
        int lo = strip.layers().min();
        int hi = strip.layers().max();
        int count = Math.min(hi, lo + (int) (core * (hi - lo + 1)));
        int first = strip.firstDepth().min() + (int) (SplitMix64.unit(SplitMix64.hash(seed ^ DEPTH_SALT, x, z))
                * (strip.firstDepth().max() - strip.firstDepth().min() + 1));
        if (strip == params.swash() && rise <= params.openRise()
                || strip == params.beach() && NoiseRank.rank(seed ^ STORM_SALT, x, z, params.stormWavelength())
                > 1.0 - params.stormShare()) {
            first = 0;
        }
        int[] depths = new int[count];
        for (int n = 0; n < count; n++) {
            depths[n] = first + n * (1 + params.gap());
        }
        return depths;
    }
}
