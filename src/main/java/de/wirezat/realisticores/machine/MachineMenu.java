package de.wirezat.realisticores.machine;

import net.minecraft.world.inventory.ContainerData;

/** Menu of a machine whose first synchronized values are burn time, full burn time, progress and total. */
public interface MachineMenu {
    int DEFAULT_BURN_TICKS = 200;

    /**
     * Gives the machine the menu belongs to.
     *
     * @return the block entity
     */
    MachineBlockEntity machine();

    /**
     * Gives the synchronized values.
     *
     * @return the values in ticks
     */
    ContainerData data();

    /**
     * Gives the remaining burn time scaled to the flame sprite.
     *
     * @param height height of the full flame in pixels
     * @return flame height in pixels, at least 1 while fuel burns
     */
    default int litProgress(int height) {
        int duration = data().get(1) == 0 ? DEFAULT_BURN_TICKS : data().get(1);
        return Math.ceilDiv(data().get(0) * height, duration);
    }

    /**
     * Gives the progress of the run.
     *
     * @return progress in ticks, 0 without a run
     */
    default int progress() {
        return data().get(2);
    }

    /**
     * Gives the length of the run.
     *
     * @return ticks the run needs, 0 without a run
     */
    default int total() {
        return data().get(3);
    }
}
