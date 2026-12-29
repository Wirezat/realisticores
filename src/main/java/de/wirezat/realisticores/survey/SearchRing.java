package de.wirezat.realisticores.survey;

import de.wirezat.realisticores.indicator.Plume;
import java.util.List;
import java.util.function.Predicate;
import java.util.stream.IntStream;
import net.minecraft.util.RandomSource;

/** The circle on a survey map that holds a sign of a deposit somewhere inside. */
public final class SearchRing {
    public static final int RADIUS = 240;
    public static final int DOTS = 32;
    private static final double MIN_OFFSET = 0.35;
    private static final double MAX_OFFSET = 0.8;
    private static final int ATTEMPTS = 16;

    private SearchRing() {
    }

    /**
     * Picks a ring centre beside a target, so the target lies inside the ring but not in its middle.
     *
     * @param target the point the ring must hold
     * @param random source of the direction and distance
     * @param land tells whether a point lies on land
     * @return a centre on land, or the last one tried if none was
     */
    public static Plume.Spot centre(Plume.Spot target, RandomSource random, Predicate<Plume.Spot> land) {
        Plume.Spot centre = target;
        for (int i = 0; i < ATTEMPTS; i++) {
            double angle = random.nextDouble() * 2.0 * Math.PI;
            double distance = RADIUS * (MIN_OFFSET + random.nextDouble() * (MAX_OFFSET - MIN_OFFSET));
            centre = new Plume.Spot(target.x() + Math.cos(angle) * distance,
                    target.z() + Math.sin(angle) * distance);
            if (land.test(centre)) {
                break;
            }
        }
        return centre;
    }

    /**
     * Lists the points that draw the ring.
     *
     * @param centre centre of the ring
     * @return evenly spread points on the ring
     */
    public static List<Plume.Spot> dots(Plume.Spot centre) {
        return IntStream.range(0, DOTS).mapToObj(i -> {
            double angle = 2.0 * Math.PI * i / DOTS;
            return new Plume.Spot(centre.x() + Math.cos(angle) * RADIUS, centre.z() + Math.sin(angle) * RADIUS);
        }).toList();
    }
}
