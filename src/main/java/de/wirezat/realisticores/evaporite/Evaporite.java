package de.wirezat.realisticores.evaporite;

import de.wirezat.realisticores.worldgen.Fault;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.ValueNoise;
import java.util.List;

/**
 * One evaporite basin with an elliptical outline.
 *
 * @param x centre X in blocks
 * @param z centre Z in blocks
 * @param longRadius half length of the long axis in blocks
 * @param shortRadius half length of the short axis in blocks
 * @param strike direction of the long axis in radians
 * @param seed seed of everything inside the basin
 * @param datum median terrain height of the inner part
 * @param folded true for a folded basin at the foot of mountains
 * @param domes salt domes of the basin
 * @param faults faults that carry the emerald veins, only in a folded basin
 * @param foldAmplitude height of the folds in blocks, 0 without folds
 * @param foldWavelength distance between two folds in blocks
 */
public record Evaporite(int x, int z, double longRadius, double shortRadius, double strike, long seed, int datum,
        boolean folded, List<SaltDome> domes, List<Fault> faults, double foldAmplitude, double foldWavelength) {
    private static final int OUTLINE_SALT = 1;

    /**
     * Gives the distance across the long axis.
     *
     * @param px world X
     * @param pz world Z
     * @return signed distance in blocks
     */
    public double across(double px, double pz) {
        return -(px - x) * Math.sin(strike) + (pz - z) * Math.cos(strike);
    }

    /**
     * Gives the distance from the centre relative to the frayed outline.
     *
     * @param px world X
     * @param pz world Z
     * @param params outline settings
     * @return 0 at the centre, below 1 inside the basin
     */
    public double edge(double px, double pz, EvaporiteParams.BasinParams params) {
        double along = (px - x) * Math.cos(strike) + (pz - z) * Math.sin(strike);
        double noise = ValueNoise.sample2(SplitMix64.hash(seed, OUTLINE_SALT, 0), px, pz, params.outlineWavelength());
        return Math.hypot(along / longRadius, across(px, pz) / shortRadius) * (1.0 + params.outlineNoise() * noise);
    }
}
