package de.wirezat.realisticores.casting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import net.neoforged.neoforge.fluids.FluidStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BasinTest {
    private static final int LOAD = 80;
    private static final int HOUR = 72_000;
    private static final int CAST = 40;

    private static FluidStack melt(String id, int amount) {
        return ModCasting.METALS.stream().filter(metal -> metal.id().equals(id)).findFirst()
                .map(metal -> new Melt(metal, amount).liquid()).orElseThrow();
    }

    private static Basin basin(String id, int amount) {
        Basin basin = new Basin();
        if (amount > 0) {
            basin.fill(melt(id, amount), false);
        }
        return basin;
    }

    private static List<Integer> amounts(List<Basin> chain) {
        return chain.stream().map(Basin::amount).toList();
    }

    @Test
    void metalRunsToItsOwnKindBeforeAnEmptyBasin() {
        List<Basin> chain = List.of(new Basin(), basin("iron", 100), basin("gold", 950));
        assertEquals(50, Basin.pour(chain, melt("gold", 50), false));
        assertEquals(List.of(0, 100, 1000), amounts(chain));
        assertEquals(30, Basin.pour(chain, melt("gold", 30), false));
        assertEquals(List.of(30, 100, 1000), amounts(chain));
    }

    @Test
    void foreignMetalIsPassedOn() {
        List<Basin> chain = List.of(basin("iron", 100), new Basin());
        assertEquals(40, Basin.pour(chain, melt("gold", 40), false));
        assertEquals(List.of(100, 40), amounts(chain));
    }

    @Test
    void foreignMetalClogsFromTheBackToTheFront() {
        List<Basin> chain = List.of(basin("iron", 100), basin("gold", 100));
        assertEquals(40, Basin.pour(chain, melt("silver", 40), true));
        assertEquals(List.of(false, false), chain.stream().map(Basin::isClogged).toList());
        assertEquals(40, Basin.pour(chain, melt("silver", 40), false));
        assertEquals(List.of(false, true), chain.stream().map(Basin::isClogged).toList());
        assertEquals(List.of(100, 140), amounts(chain));
        assertEquals(40, Basin.pour(chain, melt("silver", 40), false));
        assertTrue(chain.getFirst().isClogged());
        assertEquals(0, Basin.pour(chain, melt("silver", 40), false));
    }

    @Test
    void aFullBasinOfTheSameMetalDoesNotClog() {
        List<Basin> chain = List.of(basin("gold", 1000), basin("iron", 100));
        assertEquals(0, Basin.pour(chain, melt("gold", 40), false));
        assertFalse(chain.getLast().isClogged());
    }

    @Test
    void onlyACloggedBasinTurnsToSlag() {
        Basin basin = basin("gold", 100);
        assertEquals(0, basin.slag());
        Basin.pour(List.of(basin), melt("iron", 90), false);
        assertEquals(3, basin.slag());
    }

    @Test
    void surplusGoesOnlyToAHungryBasinOfTheSameMetal() {
        Basin basin = basin("gold", 200);
        assertFalse(basin.passOn(new Basin(), 50));
        assertFalse(basin.passOn(basin("iron", 10), 50));
        assertFalse(basin.passOn(basin("gold", 90), 50));
        assertFalse(basin.passOn(basin("gold", 80), 111));
        Basin next = basin("gold", 80);
        assertTrue(basin.passOn(next, 110));
        assertEquals(List.of(110, 170), amounts(List.of(basin, next)));
    }

    @ParameterizedTest
    @CsvSource({"2, 160, 40", "3, 360, 40"})
    void sperryliteRunsForAnHourWithoutClogging(int count, int platinum, int palladium) {
        List<Basin> chain = Stream.generate(Basin::new).limit(count).toList();
        int[] casting = new int[count];
        List<FluidStack> products = new ArrayList<>();
        int loads = 0;
        int melting = 0;
        for (int tick = 0; tick < HOUR; tick++) {
            if (products.isEmpty() && ++melting == LOAD) {
                melting = 0;
                loads++;
                products.addAll(List.of(melt("platinum", platinum), melt("palladium", palladium)));
            }
            products.forEach(product -> product.shrink(Basin.pour(chain, product, false)));
            products.removeIf(FluidStack::isEmpty);
            for (int at = 0; at < count; at++) {
                Basin basin = chain.get(at);
                if (casting[at] == 0 && basin.amount() >= Melt.INGOT) {
                    casting[at] = CAST;
                }
                if (casting[at] > 0) {
                    int done = CAST - casting[at]--;
                    basin.drain(Melt.INGOT * (done + 1) / CAST - Melt.INGOT * done / CAST, false);
                    if (at + 1 < count) {
                        basin.passOn(chain.get(at + 1), Melt.INGOT * casting[at] / CAST);
                    }
                }
            }
            assertTrue(chain.stream().noneMatch(Basin::isClogged), "clogged at tick " + tick);
        }
        assertEquals(HOUR / LOAD, loads, 1);
    }
}
