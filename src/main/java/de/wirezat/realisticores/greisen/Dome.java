package de.wirezat.realisticores.greisen;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.indicator.TrailSource;
import de.wirezat.realisticores.ore.Mineral;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * One granite dome with its greisen cap.
 *
 * @param x world X of the dome axis
 * @param z world Z of the dome axis
 * @param radius radius of the granite at its base in blocks
 * @param surfaceY original terrain height at the axis
 * @param roofY Y of the roof, the top of the greisen cap at the axis
 * @param capRadius radius of the greisen cap in blocks
 * @param capThickness thickness of the cap at the axis in blocks
 * @param stage erosion stage
 * @param skarn whether a skarn lens with marble sits on its flank
 * @param strike common direction of its veins in radians
 * @param grade factor on the graded ore shares
 * @param salt per-dome offset for its noise and veins
 */
public record Dome(int x, int z, int radius, int surfaceY, int roofY, int capRadius, int capThickness, Stage stage,
        boolean skarn, double strike, double grade, long salt) implements TrailSource {
    private static final Set<String> GRADED = OreConfig.registry().deposits().get(GraniteGreisen.ID).minerals()
            .stream().filter(Mineral::graded).map(Mineral::ore).collect(Collectors.toUnmodifiableSet());

    @Override
    public double outcrop() {
        return capRadius;
    }

    @Override
    public double placerFactor(String indicator) {
        return GRADED.contains(indicator) ? grade : 1.0;
    }
}
