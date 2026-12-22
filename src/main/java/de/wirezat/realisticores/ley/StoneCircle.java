package de.wirezat.realisticores.ley;

import de.wirezat.realisticores.worldgen.SplitMix64;
import java.util.ArrayList;
import java.util.List;

/** Lays out the ring of standing stones around a ley node. */
public final class StoneCircle {
    private static final long SALT = 0x53544F4E45L;
    private static final double JITTER = 0.25;
    private static final double LARGE_SHARE = 0.3;

    private StoneCircle() {
    }

    /**
     * One standing stone.
     *
     * @param x world X of its north-west column
     * @param z world Z of its north-west column
     * @param size width of its square footprint in blocks
     * @param height height above the ground in blocks
     */
    public record Stone(int x, int z, int size, int height) {
    }

    /**
     * Lays out the stones around one node: evenly spread on a ring, each shifted a little along it.
     *
     * @param node the node
     * @param seed world seed
     * @param params ley line settings
     * @return the stones, the same for every chunk
     */
    public static List<Stone> stones(LeyNode node, long seed, LeyParams params) {
        SplitMix64 rng = new SplitMix64(SplitMix64.hash(seed ^ SALT, node.x(), node.z()));
        double radius = params.circleRadius().pick(rng);
        int count = params.circleStones().pick(rng);
        double base = rng.nextDouble() * 2.0 * Math.PI;
        List<Stone> stones = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double angle = base + 2.0 * Math.PI * (i + rng.nextDouble(-JITTER, JITTER)) / count;
            int size = rng.nextDouble() < LARGE_SHARE ? 2 : 1;
            stones.add(new Stone(node.x() + (int) Math.round(Math.cos(angle) * radius),
                    node.z() + (int) Math.round(Math.sin(angle) * radius), size, params.stoneHeight().pick(rng)));
        }
        return stones;
    }
}
