package de.wirezat.realisticores.client.casting;

import de.wirezat.realisticores.casting.Basin;
import de.wirezat.realisticores.casting.MoldBlock;
import de.wirezat.realisticores.casting.TundishBlock;
import de.wirezat.realisticores.casting.TundishBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.fluids.FluidStack;

/** Draws the metal of a tundish: in the basin, in the gates, in the bypass behind it and falling out below. */
public final class TundishRenderer extends CastingRenderer<TundishBlockEntity> {
    private static final int SLAG = 0xFF55504C;
    private static final float FLOOR = 5;
    private static final float CHANNEL = 9;
    private static final float FILM = 0.9F;
    private static final float MOLD_FLOOR = -13;
    private static final float TANK_FLOOR = -6;

    @Override
    protected void draw(TundishBlockEntity tundish, float partialTick) {
        Basin basin = tundish.basin();
        FluidStack metal = basin.metal();
        if (!metal.isEmpty()) {
            float level = FLOOR + (CHANNEL + FILM - FLOOR) * basin.amount() / Basin.CAPACITY;
            int argb = basin.isClogged() ? SLAG : color(metal);
            surface(2, 2, 9, 10, level, argb, !basin.isClogged());
            surface(9, 6, 14, 10, level, argb, !basin.isClogged());
        }
        BlockState state = tundish.getBlockState();
        FluidStack passing = tundish.passing();
        if (!passing.isEmpty()) {
            if (state.getValue(TundishBlock.GATE_LEFT)
                    && (basin.holds(passing) || !state.getValue(TundishBlock.BYPASS_LEFT))) {
                channel(passing, 0, 2, 6, 10);
            } else if (state.getValue(TundishBlock.INTAKE) && !reaches(tundish.next(), passing)) {
                channel(passing, 0, 8, 11, 14);
                channel(passing, 5, 8, 10, 11);
            } else {
                channel(passing, 0, state.getValue(TundishBlock.BYPASS_RIGHT) ? 16 : 14, 11, 14);
            }
        }
        if (state.getValue(TundishBlock.GATE_RIGHT) && !metal.isEmpty() && reaches(tundish.next(), metal)) {
            channel(metal, 14, 16, 6, 10);
        }
        if (tundish.isPouring() && !metal.isEmpty()) {
            stream(metal, 7, 9, tundish.getLevel().getBlockState(tundish.getBlockPos().below()).getBlock()
                    instanceof MoldBlock ? MOLD_FLOOR : TANK_FLOOR, 2);
        }
    }

    /**
     * Tells whether metal runs into a tundish.
     *
     * @param tundish the tundish, null at the end of the row
     * @param metal the metal
     * @return true while it does
     */
    private static boolean reaches(TundishBlockEntity tundish, FluidStack metal) {
        return tundish != null && FluidStack.isSameFluidSameComponents(tundish.passing(), metal);
    }

    /**
     * Draws a thin layer of metal in a channel.
     *
     * @param metal the metal
     * @param x0 left end
     * @param x1 right end
     * @param z0 front end
     * @param z1 back end
     */
    private void channel(FluidStack metal, float x0, float x1, float z0, float z1) {
        surface(x0, z0, x1, z1, CHANNEL + FILM, color(metal), true);
    }

    @Override
    public AABB getRenderBoundingBox(TundishBlockEntity tundish) {
        return new AABB(tundish.getBlockPos()).expandTowards(0, -1, 0);
    }
}
