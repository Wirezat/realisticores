package de.wirezat.realisticores.placer;

import de.wirezat.realisticores.indicator.Indicators;
import de.wirezat.realisticores.ore.Indicator;
import de.wirezat.realisticores.ore.Placer;
import java.util.Optional;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** What washing a placer block gives. */
public final class PlacerYield {
    private PlacerYield() {
    }

    /**
     * Finds the heavy mineral of a placer block.
     *
     * @param state any block state
     * @return indicator of the mineral with its placer data, empty if the block is no placer
     */
    public static Optional<Indicator> of(BlockState state) {
        return Placers.mineral(state.getBlock()).flatMap(mineral -> Indicators.all().stream()
                .filter(indicator -> indicator.id().equals(mineral) && indicator.placer().isPresent()).findFirst());
    }

    /**
     * Rolls the items one washed placer block gives.
     *
     * @param placer placer data of the mineral
     * @param random random source
     * @return number of indicator items, within the yield range
     */
    public static int roll(Placer placer, RandomSource random) {
        return placer.minYield() + random.nextInt(placer.maxYield() - placer.minYield() + 1);
    }
}
