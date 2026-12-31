package de.wirezat.realisticores.client.machine;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.machine.MeltColor;
import de.wirezat.realisticores.smelter.SmelterBlockEntity;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;

/** Draws the crucible at work: the charge melts in the pot over the fire, then the pot tips and pours. */
public class CrucibleRenderer extends MachineRenderer<SmelterBlockEntity> {
    public static final ModelResourceLocation POT = model("crucible_pot");
    public static final ModelResourceLocation HOT_POT = model("crucible_pot_hot");

    private static final ResourceLocation FLAMES = part("flames_low");
    private static final ResourceLocation MELT = part("melt");
    private static final ResourceLocation MELT_SHINE = part("melt_shine");
    private static final int COLD_METAL = 0x60584F;
    private static final float PIVOT = 11.6F;
    private static final float FLOOR = 7;
    private static final float NOSE = 12.7F;
    private static final float RIM = 13.4F;

    private float sin;
    private float cos;
    private float level;

    @Override
    protected void draw(MachineRun run, float time, boolean lit) {
        boolean working = run.state() != MachineRun.State.IDLE;
        boolean twice = run.byproduct() != Items.AIR;
        MeltColor metal = MeltColor.of(run.tint());
        MeltColor byproduct = MeltColor.of(run.byproduct());
        float first = twice ? 20 * part(time, 0.6F, 0.67F) : 0;
        float angle = working ? (first + (44 - first) * part(time, twice ? 0.74F : 0.68F, 0.9F))
                * (1 - part(time, 0.93F, 1)) * Mth.DEG_TO_RAD : 0;
        sin = Mth.sin(angle);
        cos = Mth.cos(angle);
        fire(FLAMES, lit);
        tilt(angle);
        model(lit ? HOT_POT : POT);
        pose.popPose();
        if (working) {
            if (time < 0.93F) {
                melt(metal, time);
            }
            boolean skims = twice && time > 0.675F && time < 0.745F;
            if (skims || time > 0.755F && time < 0.925F) {
                pour(skims ? byproduct : metal, angle);
            }
            if (twice && time > 0.7F && time < 0.81F) {
                stream(14, 4.05F, 7.05F, 16.02F, 4.6F, 8.95F, byproduct);
                glow(16.3F, 4.5F, 8, 3, 0.4F, byproduct.melt());
            }
            if (time > 0.755F && time < 0.935F) {
                glow(16.3F, 8, 8, 4, 0.5F, metal.melt());
            }
        }
        if (lit) {
            glow(8, 3, 8, 8, 0.25F, FIRE);
            glow(8, 17, 8, 8, 0.2F, working ? metal.glow() : FIRE);
        }
    }

    /**
     * Turns the pose around the axle of the pot, to be undone with popPose.
     *
     * @param angle angle to the right in radians
     */
    private void tilt(float angle) {
        pose.pushPose();
        pose.translate(8, PIVOT, 0);
        pose.mulPose(Axis.ZP.rotation(angle));
        pose.translate(-8, -PIVOT, 0);
    }

    /**
     * Draws the melt in the pot, level however far the pot is tipped, with the solid rest of the charge on it.
     *
     * @param color colours of the melt
     * @param time point in the run, 0 to 1
     */
    private void melt(MeltColor color, float time) {
        level = Math.min(12.2F, PIVOT - 5 * sin + 1.1F * cos + 0.15F) - 2.6F * part(time, 0.85F, 0.93F);
        melt(opaque(MELT), opaque(color.melt()));
        melt(clear(MELT_SHINE), opaque(color.hot()));
        float melted = part(time, 0.08F, 0.55F);
        if (melted < 1) {
            charge(color.melt(), melted);
        }
    }

    /**
     * Draws one layer of the level surface, wider in the middle and with the nose on the right.
     *
     * @param target target of the corners
     * @param argb colour the texture is multiplied with
     */
    private void melt(VertexConsumer target, int argb) {
        strip(target, 5, 6, -2, 2, FLOOR, argb);
        strip(target, 6, 10, -3, 3, FLOOR, argb);
        strip(target, 10, 11, -2, 2, FLOOR, argb);
        strip(target, 7, 9, 3, 5, NOSE, argb);
    }

    /**
     * Draws a strip of the level surface as far as it lies inside the tipped pot.
     *
     * @param target target of the corners
     * @param z0 front end
     * @param z1 back end
     * @param left left wall in the upright pot, measured from its middle
     * @param right right wall in the upright pot, measured from its middle
     * @param bottom height of the ground in the upright pot
     * @param argb colour the texture is multiplied with
     */
    private void strip(VertexConsumer target, float z0, float z1, float left, float right, float bottom, int argb) {
        float up = level - PIVOT;
        float from = (left + up * sin) / cos;
        float to = (right + up * sin) / cos;
        if (sin > 0.001F) {
            from = Math.max(from, (bottom - PIVOT - up * cos) / sin);
            to = Math.min(to, (RIM - PIVOT - up * cos) / sin);
        } else if (level < bottom) {
            return;
        }
        if (to > from) {
            surface(target, 8 + from, z0, 8 + to, z1, level, argb);
        }
    }

    /**
     * Draws the pieces of the charge that have not melted yet.
     *
     * @param melt colour of the melt as 0xRRGGBB
     * @param melted share of the charge that has melted, 0 to 1
     */
    private void charge(int melt, float melted) {
        VertexConsumer target = opaque(BLANK);
        for (int column = 2; column < 6; column++) {
            for (int row = 2; row < 6; row++) {
                boolean outside = (column == 2 || column == 5) && (row == 2 || row == 5);
                if (!outside && noise(column, row) > melted) {
                    int warm = mix(COLD_METAL, melt, noise(row, column) > 0.5 ? 0.75F : 0.25F);
                    surface(target, Math.max(5, 2 * column), Math.max(5, 2 * row), Math.min(11, 2 * column + 2),
                            Math.min(11, 2 * row + 2), level + 0.02F,
                            opaque(mix(warm, mix(0, melt, 0.76F), melted)));
                }
            }
        }
    }

    /**
     * Gives a fixed pseudo random number of a cell.
     *
     * @param x column
     * @param y row
     * @return number from 0 to 1
     */
    private static double noise(int x, int y) {
        return Mth.frac(Math.sin(x * 12.9 + y * 78.2) * 43758.5);
    }

    /**
     * Draws the melt that runs over the nose of the pot into the launder.
     *
     * @param color colours of the melt
     * @param angle angle of the pot in radians
     */
    private void pour(MeltColor color, float angle) {
        stream(12.1F, 7.2F, 6.7F, 16.02F, 7.6F, 9.3F, color);
        tilt(angle);
        stream(10.6F, 12.7F, 7.05F, 13.05F, 13, 8.95F, color);
        pose.popPose();
        float x = Math.max(12.1F, 8 + 5 * cos + 1.1F * sin - 0.35F);
        float y = PIVOT - 5 * sin + 1.1F * cos;
        stream(x, 7.5F, 7.1F, x + 0.5F, y + 0.2F, 8.9F, color);
        glow(x, 8, 8, 3, 0.4F, color.melt());
    }
}
