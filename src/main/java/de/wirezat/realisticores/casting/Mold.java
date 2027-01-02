package de.wirezat.realisticores.casting;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** What a mold casts. */
public enum Mold {
    NUGGET(Melt.INGOT, 5),
    INGOT(Melt.INGOT, 5),
    BLOCK(Melt.BLOCK, 12),
    BUCKET(1000, 4);

    private final int amount;
    private final int height;

    /**
     * Creates the mold.
     *
     * @param amount metal of a full cast in mB
     * @param height height of the block in pixels
     */
    Mold(int amount, int height) {
        this.amount = amount;
        this.height = height;
    }

    /**
     * Gives the metal of a full cast.
     *
     * @return amount in mB
     */
    public int amount() {
        return amount;
    }

    /**
     * Gives the height of the block.
     *
     * @return height in pixels
     */
    public int height() {
        return height;
    }

    /**
     * Tells whether the mold can cast a metal.
     *
     * @param metal the metal
     * @return false if the metal has no such item
     */
    boolean casts(MoltenMetal metal) {
        return switch (this) {
            case NUGGET -> metal.castItems().nugget().isPresent();
            case INGOT -> true;
            case BLOCK -> metal.castItems().block().isPresent();
            case BUCKET -> metal.bucket() != Items.AIR;
        };
    }

    /**
     * Gives how much metal the next cast uses up. The nugget mold also takes the rest that is too little for a nugget.
     *
     * @param available amount in the tundish in mB
     * @param rest amount of the same metal the last cast has left in the mold in mB
     * @return amount in mB, 0 if it is not enough for a cast
     */
    int take(int available, int rest) {
        if (this == NUGGET && available + rest >= Melt.NUGGET && available < amount + Melt.NUGGET) {
            return available;
        }
        return available < amount ? 0 : amount;
    }

    /**
     * Gives what a cast turns into.
     *
     * @param metal the metal
     * @param used metal of the cast in mB
     * @return the finished item, empty if a data pack has taken it away during the cast
     */
    ItemStack result(MoltenMetal metal, int used) {
        return switch (this) {
            case NUGGET -> new ItemStack(metal.castItems().nugget().orElse(Items.AIR), used / Melt.NUGGET);
            case INGOT -> new ItemStack(metal.castItems().ingot());
            case BLOCK -> new ItemStack(metal.castItems().block().orElse(Items.AIR));
            case BUCKET -> new ItemStack(metal.bucket());
        };
    }
}
