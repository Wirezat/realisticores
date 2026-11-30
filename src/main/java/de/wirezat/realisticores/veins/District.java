package de.wirezat.realisticores.veins;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.indicator.TrailSource;
import de.wirezat.realisticores.ore.Deposit;
import de.wirezat.realisticores.ore.Indicator;
import de.wirezat.realisticores.ore.Mineral;
import de.wirezat.realisticores.ore.Placer;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * One ore vein district: an andesite cover with a swarm of steep quartz veins below a hot spring.
 *
 * @param x world X of the centre
 * @param z world Z of the centre
 * @param surfaceY original terrain height at the centre
 * @param radius radius of the andesite cover in blocks
 * @param strike common direction of the veins in radians
 * @param grade factor on the graded ore shares, gold and silver
 * @param salt per-district offset for its noise and veins
 */
public record District(int x, int z, int surfaceY, int radius, double strike, double grade, long salt)
        implements TrailSource {
    private static final Set<String> GRADED = graded();

    @Override
    public double outcrop() {
        return radius;
    }

    @Override
    public double placerFactor(String indicator) {
        return GRADED.contains(indicator) ? grade : 1.0;
    }

    /**
     * Finds the indicators whose placers hold a graded ore.
     *
     * @return indicator ids
     */
    private static Set<String> graded() {
        Deposit deposit = OreConfig.registry().deposits().get(OreVeins.ID);
        Set<String> ores = deposit.minerals().stream().filter(Mineral::graded).map(Mineral::ore)
                .collect(Collectors.toSet());
        return deposit.indicators().stream()
                .filter(indicator -> indicator.placer().flatMap(Placer::ore).filter(ores::contains)
                        .isPresent())
                .map(Indicator::id).collect(Collectors.toUnmodifiableSet());
    }
}
