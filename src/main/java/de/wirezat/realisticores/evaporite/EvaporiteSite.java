package de.wirezat.realisticores.evaporite;

import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.Arrays;

/**
 * Terrain facts of one basin.
 *
 * @param datum median terrain height of the inner part
 * @param relief difference between the highest and the lowest inner point
 * @param highRimPoints points on the rim that stand at least {@code foldedRise} above the datum
 */
public record EvaporiteSite(int datum, int relief, int highRimPoints) {
    private static final int RING_POINTS = 8;

    /**
     * Samples the terrain at the centre, on the half ellipse and on the rim.
     *
     * @param x centre X
     * @param z centre Z
     * @param longRadius half length of the long axis
     * @param shortRadius half length of the short axis
     * @param strike direction of the long axis in radians
     * @param probe terrain reader
     * @param params relief settings
     * @return the site facts
     */
    public static EvaporiteSite measure(int x, int z, double longRadius, double shortRadius, double strike,
            TerrainProbe probe, EvaporiteParams.ReliefParams params) {
        int[] inner = new int[RING_POINTS + 1];
        int[] rim = new int[RING_POINTS];
        inner[RING_POINTS] = probe.terrainHeight(x, z);
        for (int i = 0; i < RING_POINTS; i++) {
            double angle = 2.0 * Math.PI * i / RING_POINTS;
            double along = Math.cos(angle) * longRadius;
            double across = Math.sin(angle) * shortRadius;
            double dx = along * Math.cos(strike) - across * Math.sin(strike);
            double dz = along * Math.sin(strike) + across * Math.cos(strike);
            inner[i] = probe.terrainHeight(x + (int) Math.round(dx / 2.0), z + (int) Math.round(dz / 2.0));
            rim[i] = probe.terrainHeight(x + (int) Math.round(dx), z + (int) Math.round(dz));
        }
        return of(inner, rim, params);
    }

    /**
     * Derives the site facts from sampled heights.
     *
     * @param inner heights inside the basin
     * @param rim heights on the rim
     * @param params relief settings
     * @return the site facts
     */
    public static EvaporiteSite of(int[] inner, int[] rim, EvaporiteParams.ReliefParams params) {
        int[] sorted = inner.clone();
        Arrays.sort(sorted);
        int datum = sorted[sorted.length / 2];
        int high = (int) Arrays.stream(rim).filter(y -> y >= datum + params.foldedRise()).count();
        return new EvaporiteSite(datum, sorted[sorted.length - 1] - sorted[0], high);
    }

    /**
     * Tells whether the basin would lie in high mountains.
     *
     * @param params relief settings
     * @return true if there is no basin here
     */
    public boolean mountain(EvaporiteParams.ReliefParams params) {
        return relief > params.mountainRelief();
    }

    /**
     * Tells whether the basin lies at the foot of mountains and is folded.
     *
     * @param params relief settings
     * @return true with enough high rim points
     */
    public boolean folded(EvaporiteParams.ReliefParams params) {
        return highRimPoints >= params.foldedPoints();
    }
}
