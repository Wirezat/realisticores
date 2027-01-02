package de.wirezat.realisticores.client.machine;

import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.smelter.SmelterMenu.MoltenPlace;
import de.wirezat.realisticores.smelter.SmelterRecipe;
import de.wirezat.realisticores.smelter.Station;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** When the moving parts of a smelter pour the melt, as points in the run from 0 to 1. */
enum Tap {
    CRUCIBLE(0.6F, 0.8F, 0.925F, 0.74F, 0.8F),
    SHAFT_FURNACE(0.72F, 0.77F, 0.88F, 0.89F, 0.95F),
    PHLEGETHON_FORGE(0.62F, 0.76F, 0.87F, 0.9F, 0.95F);

    private final float opens;
    private final float metalFrom;
    private final float metalTo;
    private final float byproductFrom;
    private final float byproductTo;

    /**
     * Creates the times of a smelter.
     *
     * @param opens last point before anything runs out
     * @param metalFrom point at which the metal starts to reach its slot
     * @param metalTo point at which all of it is there
     * @param byproductFrom point at which the byproduct starts to reach its slot
     * @param byproductTo point at which all of it is there
     */
    Tap(float opens, float metalFrom, float metalTo, float byproductFrom, float byproductTo) {
        this.opens = opens;
        this.metalFrom = metalFrom;
        this.metalTo = metalTo;
        this.byproductFrom = byproductFrom;
        this.byproductTo = byproductTo;
    }

    /**
     * Gives the times of a smelter.
     *
     * @param station the furnace
     * @return its times
     */
    static Tap of(Station station) {
        return valueOf(station.name());
    }

    /**
     * Tells whether the result of a run never gets liquid enough to run out.
     *
     * @param run what the smelter does
     * @return true for a metal that stays solid
     */
    static boolean holdsBack(MachineRun run) {
        return run.tint() != Items.AIR && SmelterRecipe.melt(new ItemStack(run.tint())).isEmpty();
    }

    /**
     * Gives the moment of the animation to show.
     *
     * @param run what the smelter does
     * @param share share of the run that has passed, 0 to 1
     * @return the same point, the end while the products cool and never more than the last point before the pouring for
     *         a metal that stays solid
     */
    float point(MachineRun run, float share) {
        float point = run.state() == MachineRun.State.COOLING ? 1 : share;
        return point > opens && holdsBack(run) ? opens : point;
    }

    /**
     * Gives how much of a product has reached its slot.
     *
     * @param place slot of the product
     * @param share share of the melting that has passed, 0 to 1
     * @return share of the product, 0 to 1
     */
    float arrived(MoltenPlace place, float share) {
        boolean metal = place == MoltenPlace.RESULT;
        float from = metal ? metalFrom : byproductFrom;
        float to = metal ? metalTo : byproductTo;
        return Math.clamp((share - from) / (to - from), 0, 1);
    }
}
