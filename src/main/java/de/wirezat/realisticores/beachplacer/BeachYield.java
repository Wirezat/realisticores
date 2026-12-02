package de.wirezat.realisticores.beachplacer;

import de.wirezat.realisticores.ore.ActiveMineral;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.RandomSource;

/** What one wash of heavy mineral sand gives: draws by the shares of the switched-on minerals. */
public final class BeachYield {
    private static final Map<String, String> ITEMS = Map.of("beach_ilmenite", "realisticores:ilmenite",
            "zircon", "realisticores:zircon", "monazite", "realisticores:monazite");

    private BeachYield() {
    }

    /**
     * Draws minerals; each draw picks one mineral by its share or nothing, and a switched-off mineral leaves its
     * share empty.
     *
     * @param minerals active minerals of the beach placer with their shares
     * @param draws number of draws
     * @param random random source
     * @return item id to count, only items drawn at least once
     */
    public static Map<String, Integer> roll(List<ActiveMineral> minerals, int draws, RandomSource random) {
        Map<String, Integer> found = new LinkedHashMap<>();
        for (int i = 0; i < draws; i++) {
            double r = random.nextDouble();
            for (ActiveMineral mineral : minerals) {
                if (r < mineral.fraction()) {
                    if (mineral.enabled() && ITEMS.containsKey(mineral.ore())) {
                        found.merge(ITEMS.get(mineral.ore()), 1, Integer::sum);
                    }
                    break;
                }
                r -= mineral.fraction();
            }
        }
        return found;
    }
}
