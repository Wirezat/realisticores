package de.wirezat.realisticores.ophiolite;

import de.wirezat.realisticores.worldgen.SplitMix64;
import java.util.ArrayList;
import java.util.List;

/** Derives the chromitite lenses of a massif from the world seed; pure, without world access. */
public final class Pods {
    private static final long SALT = 0x4F5048504F4453L;
    private static final double CORE = 0.5;
    private static final double WIDTH = 0.6;
    private static final int TOP = 12;
    private static final int BOTTOM_MARGIN = 4;

    private final OphioliteParams params;

    /**
     * Creates the lens rule.
     *
     * @param params generation settings
     */
    public Pods(OphioliteParams params) {
        this.params = params;
    }

    /**
     * Lists the lenses of a massif.
     *
     * @param m the massif
     * @param seed world seed
     * @return its lenses, empty for most massifs
     */
    public List<Pod> of(Massif m, long seed) {
        OphioliteParams.PodParams p = params.pods();
        SplitMix64 rng = new SplitMix64(SplitMix64.hash(seed ^ SALT, m.x(), m.z()));
        if (rng.nextDouble() >= p.chance()) {
            return List.of();
        }
        List<Pod> pods = new ArrayList<>();
        double deepest = m.depth() * (1.0 - CORE * CORE) - BOTTOM_MARGIN;
        for (int i = p.count().pick(rng); i > 0; i--) {
            double r = CORE * (1.0 - params.body().edgeNoise()) * Math.sqrt(rng.nextDouble());
            double turn = rng.nextDouble() * 2.0 * Math.PI;
            double u = r * m.halfLong() * Math.cos(turn);
            double v = r * m.halfShort() * Math.sin(turn);
            double length = p.length().pick(rng);
            double thickness = p.thickness().pick(rng);
            double angle = rng.nextDouble() * Math.PI;
            pods.add(new Pod(m.x() + u * Math.cos(m.angle()) - v * Math.sin(m.angle()),
                    TOP + rng.nextDouble() * Math.max(0.0, deepest - TOP),
                    m.z() + u * Math.sin(m.angle()) + v * Math.cos(m.angle()), length / 2.0, WIDTH * length / 2.0,
                    thickness / 2.0, Math.cos(angle), Math.sin(angle)));
        }
        return pods;
    }

    /**
     * Tells whether a block lies in one of the lenses.
     *
     * @param pods lenses of the massif
     * @param x world X
     * @param depth blocks from the surface of the column down to the block
     * @param z world Z
     * @return true inside a lens
     */
    public static boolean holds(List<Pod> pods, int x, int depth, int z) {
        return near(pods, x, depth, z, 0.0);
    }

    /**
     * Tells whether a block lies in one of the lenses grown by a halo on every axis.
     *
     * @param pods lenses of the massif
     * @param x world X
     * @param depth blocks from the surface of the column down to the block
     * @param z world Z
     * @param halo blocks added to each half axis
     * @return true inside a grown lens
     */
    public static boolean near(List<Pod> pods, int x, int depth, int z, double halo) {
        for (Pod pod : pods) {
            double dx = x - pod.x();
            double dz = z - pod.z();
            double along = (dx * pod.cos() + dz * pod.sin()) / (pod.halfLong() + halo);
            double across = (-dx * pod.sin() + dz * pod.cos()) / (pod.halfWide() + halo);
            double up = (depth - pod.depth()) / (pod.halfHigh() + halo);
            if (along * along + across * across + up * up <= 1.0) {
                return true;
            }
        }
        return false;
    }
}
