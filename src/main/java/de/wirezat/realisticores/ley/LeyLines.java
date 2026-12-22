package de.wirezat.realisticores.ley;

import de.wirezat.realisticores.impact.Impact;
import de.wirezat.realisticores.impact.ImpactGenerator;
import de.wirezat.realisticores.impact.ImpactSize;
import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.SplitMix64;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Predicate;

/** Lays out the ley lines of the large craters and finds their nodes. */
public final class LeyLines {
    private static final long SALT = 0x4C45594C494E45L;
    private static final int CACHE = 4096;

    private final ImpactGenerator craters;
    private final LeyParams params;
    private final Memo<Impact, List<LeyLine>> lines = new Memo<>(CACHE);

    /**
     * Creates the layout.
     *
     * @param craters source of the craters
     * @param params line settings
     */
    public LeyLines(ImpactGenerator craters, LeyParams params) {
        this.craters = craters;
        this.params = params;
    }

    /**
     * Gives the lines of one crater: evenly spread around it, each turned a little, cached per crater.
     *
     * @param impact the crater
     * @return its lines, each starting at the crater centre
     */
    public List<LeyLine> of(Impact impact) {
        return lines.get(impact, key -> {
            SplitMix64 rng = new SplitMix64(SplitMix64.mix(impact.seed() ^ SALT));
            int count = params.lines().pick(rng);
            double base = rng.nextDouble() * 2.0 * Math.PI;
            double spread = Math.toRadians(params.spread());
            List<LeyLine> out = new ArrayList<>(count);
            for (int i = 0; i < count; i++) {
                double angle = base + 2.0 * Math.PI * i / count + rng.nextDouble(-spread, spread);
                double length = params.length().pick(rng);
                out.add(new LeyLine(impact.x(), impact.z(), impact.x() + Math.cos(angle) * length,
                        impact.z() + Math.sin(angle) * length));
            }
            return List.copyOf(out);
        });
    }

    /**
     * Lists the lines of every large crater close enough for its lines to reach a position.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param margin distance beyond the longest line still searched, in blocks
     * @param exists tells whether a crater was carved
     * @return the lines
     */
    public List<LeyLine> near(long seed, int x, int z, int margin, Predicate<Impact> exists) {
        List<LeyLine> out = new ArrayList<>();
        for (Impact impact : craters.near(seed, x, z, (int) Math.ceil(params.length().max()) + margin)) {
            if (impact.size() == ImpactSize.LARGE && exists.test(impact)) {
                out.addAll(of(impact));
            }
        }
        return out;
    }

    /**
     * Lists the nodes of the lines near a position: the centres of their craters and the points where lines of
     * different craters cross.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param margin distance beyond the longest line still searched, in blocks
     * @param exists tells whether a crater was carved
     * @return the nodes, each once
     */
    public List<LeyNode> nodes(long seed, int x, int z, int margin, Predicate<Impact> exists) {
        return nodes(near(seed, x, z, margin, exists));
    }

    /**
     * Lists the nodes of some lines: the centres of their craters and the points where lines of different craters
     * cross.
     *
     * @param near the lines
     * @return the nodes, each once
     */
    public static List<LeyNode> nodes(List<LeyLine> near) {
        Set<LeyNode> nodes = new LinkedHashSet<>();
        for (LeyLine line : near) {
            nodes.add(new LeyNode((int) line.x0(), (int) line.z0(), true));
        }
        for (int i = 0; i < near.size(); i++) {
            for (int j = i + 1; j < near.size(); j++) {
                crossing(near.get(i), near.get(j)).ifPresent(nodes::add);
            }
        }
        return List.copyOf(nodes);
    }

    /**
     * Finds where two lines of different craters cross.
     *
     * @param a one line
     * @param b the other line
     * @return the crossing, empty for lines of the same crater or lines that do not meet
     */
    private static Optional<LeyNode> crossing(LeyLine a, LeyLine b) {
        if (a.x0() == b.x0() && a.z0() == b.z0()) {
            return Optional.empty();
        }
        double ax = a.x1() - a.x0();
        double az = a.z1() - a.z0();
        double bx = b.x1() - b.x0();
        double bz = b.z1() - b.z0();
        double den = ax * bz - az * bx;
        if (den == 0.0) {
            return Optional.empty();
        }
        double t = ((b.x0() - a.x0()) * bz - (b.z0() - a.z0()) * bx) / den;
        double u = ((b.x0() - a.x0()) * az - (b.z0() - a.z0()) * ax) / den;
        if (t < 0.0 || t > 1.0 || u < 0.0 || u > 1.0) {
            return Optional.empty();
        }
        return Optional.of(new LeyNode((int) Math.round(a.x0() + t * ax), (int) Math.round(a.z0() + t * az), false));
    }
}
