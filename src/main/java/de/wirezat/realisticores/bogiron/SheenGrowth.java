package de.wirezat.realisticores.bogiron;

import java.util.OptionalInt;
import java.util.function.IntFunction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;

/** Finds where iron sheen regrows above a bog iron block under still water. */
public final class SheenGrowth {
    private SheenGrowth() {
    }

    /**
     * Finds the air block right above still water over an ore block.
     *
     * @param above block {@code k} blocks above the ore, {@code k} from 1
     * @param maxDepth deepest water on which sheen regrows
     * @return distance from the ore to that air block; empty without 1 to {@code maxDepth} water sources below air
     */
    public static OptionalInt target(IntFunction<BlockState> above, int maxDepth) {
        int k = 1;
        while (k <= maxDepth && above.apply(k).getFluidState().isSourceOfType(Fluids.WATER)) {
            k++;
        }
        return k > 1 && above.apply(k).isAir() ? OptionalInt.of(k) : OptionalInt.empty();
    }
}
