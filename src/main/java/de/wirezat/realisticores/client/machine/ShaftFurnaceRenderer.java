package de.wirezat.realisticores.client.machine;

import com.mojang.blaze3d.vertex.VertexConsumer;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.machine.MeltColor;
import de.wirezat.realisticores.smelter.SmelterBlockEntity;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;

/** Draws the shaft furnace at work: bellows pump, metal and slag rise and are tapped one after the other. */
public class ShaftFurnaceRenderer extends MachineRenderer<SmelterBlockEntity> {
    public static final ModelResourceLocation LUMPS = model("shaft_furnace_lumps");
    public static final ModelResourceLocation HOT_LUMPS = model("shaft_furnace_lumps_hot");

    private static final ResourceLocation FLAMES = part("flames_high");
    private static final ResourceLocation MELT = part("melt_calm");
    private static final ResourceLocation MELT_SHINE = part("melt_calm_shine");
    private static final ResourceLocation CHARGE = part("charge");
    private static final ResourceLocation WOOD = part("wood");
    private static final ResourceLocation BELLOWS =
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "block/shaft_furnace_bellows");
    private static final Direction[] OPEN = {Direction.UP, Direction.NORTH, Direction.WEST, Direction.EAST};
    private static final float GROUND = 1.6F;
    private static final float[][] LYING =
            {{5.6F, 5.8F, 13.8F}, {10.4F, 6.4F, 13.9F}, {6.4F, 10.4F, 14}, {9.8F, 10, 14.1F}};

    @Override
    protected void draw(MachineRun run, float time, boolean lit) {
        boolean working = run.state() != MachineRun.State.IDLE;
        MeltColor metal = MeltColor.of(run.tint());
        fire(FLAMES, lit);
        box(opaque(lit ? CHARGE : COAL), 2.15F, 8.4F, 2.15F, 13.85F, 12.6F, 13.85F, opaque(WHITE), lit, ALL);
        model(lit ? HOT_LUMPS : LUMPS);
        bellows(working ? time : 0);
        if (working) {
            charge(MeltingItems.SHAFT_FURNACE, run, time, 5.2F, 3, LYING);
            float rise = 2 + 5 * part(time, 0.05F, 0.68F) - 4.6F * part(time, 0.72F, 0.85F);
            melt(GROUND, rise, metal);
            if (time > 0.73F && time < 0.88F) {
                stream(13.8F, 8.02F, 7.05F, 16.02F, 8.6F, 8.95F, metal);
                glow(16.3F, 8.6F, 8, 4, 0.5F, metal.melt());
            }
            if (run.byproduct() != Items.AIR) {
                slag(MeltColor.of(run.byproduct()), rise, time);
            }
        }
        if (lit) {
            glow(8, 4, 8, 8, 0.3F, FIRE);
            glow(8, 16.5F, 8, 8, 0.2F, working ? metal.glow() : FIRE);
        }
    }

    /**
     * Draws the bellows in the left wall.
     *
     * @param time point in the run, 0 to 1
     */
    private void bellows(float time) {
        float top = 13 - 2.6F * (0.5F + 0.5F * Mth.sin(time * 16 * Mth.PI));
        box(opaque(WOOD), 0.9F, 3, 3, 1.95F, top, 13, opaque(WHITE), false, ALL);
        VertexConsumer target = opaque(BELLOWS);
        for (int corner = 0; corner < 4; corner++) {
            boolean back = corner < 2;
            boolean upper = corner % 3 == 0;
            corner(target, 0.85F, upper ? top : 3, back ? 13 : 3, (back ? 3 : 13) / 16F, (upper ? 3 : 13) / 16F,
                    opaque(WHITE), false, Direction.EAST);
        }
    }

    /**
     * Draws a layer of melt that fills the shaft.
     *
     * @param bottom lower end
     * @param top upper end
     * @param color colours of the melt
     */
    private void melt(float bottom, float top, MeltColor color) {
        box(opaque(MELT), 2.1F, bottom, 2.1F, 13.9F, top, 13.9F, opaque(color.melt()), true, OPEN);
        box(clear(MELT_SHINE), 2.1F, bottom, 2.1F, 13.9F, top, 13.9F, opaque(color.hot()), true, OPEN);
    }

    /**
     * Draws the slag on the metal and the slag that runs out at the front.
     *
     * @param color colours of the slag
     * @param rise height of the metal
     * @param time point in the run, 0 to 1
     */
    private void slag(MeltColor color, float rise, float time) {
        float top = rise + 1.6F * part(time, 0.1F, 0.7F) - 1.6F * part(time, 0.86F, 0.94F);
        if (top - rise > 0.1F) {
            melt(rise, top, color);
        }
        if (time > 0.86F && time < 0.97F) {
            VertexConsumer target = opaque(BLANK);
            box(target, 7, 1, -0.02F, 9, 2, 0, opaque(mix(color.melt(), color.hot(), 0.7F)), true, Direction.NORTH);
            box(target, 7, 0, -0.02F, 9, 1, 0, opaque(mix(color.melt(), color.hot(), 0.35F)), true, Direction.NORTH);
            glow(8, 1.5F, -0.3F, 4, 0.5F, color.melt());
        }
    }
}
