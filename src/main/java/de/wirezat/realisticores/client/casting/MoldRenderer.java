package de.wirezat.realisticores.client.casting;

import de.wirezat.realisticores.casting.Cast;
import de.wirezat.realisticores.casting.Mold;
import de.wirezat.realisticores.casting.MoldBlock;
import de.wirezat.realisticores.casting.MoldBlockEntity;
import de.wirezat.realisticores.machine.MeltColor;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.BucketItem;
import net.neoforged.neoforge.fluids.FluidStack;

/** Draws the metal in a mold: glowing while it runs in and in a bucket, dull once the cast is finished. */
public final class MoldRenderer extends CastingRenderer<MoldBlockEntity> {
    private static final int DULL = 0xFF967869;
    private static final int SHADE = 0xFFCCCCCC;
    private static final float DULLNESS = 0.45F;
    private static final float GAP = 0.1F;
    private static final int[] PITS = {3, 7, 11};

    @Override
    protected void draw(MoldBlockEntity entity, float partialTick) {
        Cast cast = entity.cast();
        Mold mold = ((MoldBlock) entity.getBlockState().getBlock()).mold();
        if (cast.isCasting()) {
            metal(mold, cast.share(), color(cast.metal()), true);
        } else if (cast.isFinished() && cast.item().getItem() instanceof BucketItem bucket) {
            metal(mold, 1, color(new FluidStack(bucket.content, 1)), true);
        } else if (cast.isFinished()) {
            int melt = 0xFF000000 | MeltColor.of(cast.item().getItem()).melt();
            metal(mold, 1, FastColor.ARGB32.multiply(FastColor.ARGB32.lerp(DULLNESS, melt, DULL), SHADE), false);
        }
    }

    /**
     * Draws the surface of the metal.
     *
     * @param mold the mold
     * @param share how full it is, 0 to 1
     * @param argb colour of the metal
     * @param glowing whether it shines by itself
     */
    private void metal(Mold mold, float share, int argb, boolean glowing) {
        switch (mold) {
            case NUGGET -> {
                for (int x : PITS) {
                    for (int z : PITS) {
                        surface(x, z, x + 2, z + 2, 3 + (2 - GAP) * share, argb, glowing);
                    }
                }
            }
            case INGOT -> {
                float level = 2 + (3 - GAP) * share;
                int shelf = level > 4 ? 1 : 0;
                surface(4 - shelf, 6 - shelf, 12 + shelf, 10 + shelf, level, argb, glowing);
            }
            case BLOCK -> surface(3, 3, 13, 13, 2 + (10 - GAP) * share, argb, glowing);
            case BUCKET -> {
                float level = 3 + 8 * share;
                surface(6, 6, 10, 10, level, argb, glowing);
                if (level > 6) {
                    surface(5, 6, 6, 10, level, argb, glowing);
                    surface(10, 6, 11, 10, level, argb, glowing);
                    surface(6, 5, 10, 6, level, argb, glowing);
                    surface(6, 10, 10, 11, level, argb, glowing);
                }
            }
        }
    }
}
