package de.wirezat.realisticores.client.machine;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.machine.MeltColor;
import de.wirezat.realisticores.smelter.SmelterBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Draws the phlegethon forge at work: a pan dips the ores into a river of fire, rises, tips and pours the metal. */
public class PhlegethonForgeRenderer extends MachineRenderer<SmelterBlockEntity> {
    public static final ModelResourceLocation PAN = model("phlegethon_forge_pan");
    public static final ModelResourceLocation HOT_PAN = model("phlegethon_forge_pan_hot");
    public static final ModelResourceLocation GRATE = model("phlegethon_forge_grate");
    public static final ModelResourceLocation HOT_GRATE = model("phlegethon_forge_grate_hot");

    private static final ResourceLocation CHAIN = part("phlegethon_chain");
    private static final ResourceLocation LICK = part("phlegethon_lick");
    private static final ResourceLocation STAR_LICK = part("phlegethon_lick_star");
    private static final ResourceLocation MELT = part("melt");
    private static final ResourceLocation MELT_SHINE = part("melt_shine");
    private static final int FLOW = 0xFF7A18;
    private static final int STAR_FLOW = 0x4EA2E8;
    private static final int STAR_LIGHT = 0xFFF3C0;
    private static final float RAISED = 10.4F;
    private static final float DEPTH = 5.1F;
    private static final float HOOP = 2.2F;
    private static final float TILT = 0.45F;
    private static final float SURFACE = 6;
    private static final int FIELD = 2;
    private static final float STAR_SIZE = 4.64F;
    private static final float ORE_SIZE = 3.8F;
    private static final float[][] ORES = {{5.9F, 6.6F, 0}, {10.1F, 6.6F, 0}, {8, 9.8F, 0.3F}, {8, 7.4F, 1.3F}};

    private float rim;
    private float sin;
    private float cos;

    @Override
    protected void draw(MachineRun run, float time, boolean lit) {
        boolean working = run.state() != MachineRun.State.IDLE;
        boolean twice = run.byproduct() != Items.AIR;
        float end = twice ? 0.93F : 0.9F;
        rim = working ? RAISED - DEPTH * (part(time, 0.17F, 0.27F) - part(time, 0.5F, 0.62F)) : RAISED;
        float angle = working ? TILT * (0.45F * part(time, 0.62F, 0.7F) + 0.55F * part(time, 0.7F, end))
                * (1 - part(time, 0.94F, 1)) : 0;
        sin = Mth.sin(angle);
        cos = Mth.cos(angle);
        river(run.star(), lit);
        model(lit ? HOT_GRATE : GRATE);
        pan(angle, working && part(time, 0.2F, 0.32F) - 0.75F * part(time, 0.6F, 0.9F) > 0.5F);
        if (working) {
            ores(run, time);
            melt(MeltColor.of(twice && time > 0.84F ? run.byproduct() : run.tint()),
                    part(time, 0.36F, 0.5F) * (1 - part(time, 0.7F, end)), angle > 0.05F);
            if (time > 0.7F && time < end + 0.02F) {
                boolean late = twice && time > 0.85F;
                pour(MeltColor.of(late ? run.byproduct() : run.tint()), late, time < end);
            }
        }
        if (run.star()) {
            star(7, 3.7F, 1.3F, 0);
        }
        if (lit) {
            int color = run.star() ? STAR_FLOW : FLOW;
            glow(8, 4, 0, 7, 0.14F, color);
            glow(8, 9, 8, 7, 0.16F, color);
        }
    }

    /**
     * Draws the river of fire as seen from above and through the opening, in small fields.
     *
     * @param star whether a nether star heats it
     * @param lit whether fuel burns
     */
    private void river(boolean star, boolean lit) {
        String heat = lit ? "" : "_cold";
        VertexConsumer top = opaque(part("phlegethon_river" + (star ? "_star_top" : "") + heat));
        for (int x = 2; x < 14; x += FIELD) {
            for (int z = 2; z < 14; z += FIELD) {
                flow(top, x + FIELD, SURFACE, z, 16 - z);
                flow(top, x + FIELD, SURFACE, z + FIELD, 16 - z - FIELD);
                flow(top, x, SURFACE, z + FIELD, 16 - z - FIELD);
                flow(top, x, SURFACE, z, 16 - z);
            }
        }
        VertexConsumer front = opaque(part("phlegethon_river" + (star ? "_star_front" : "") + heat));
        for (int x = 2; x < 14; x += FIELD) {
            for (int y = 0; y < SURFACE; y += FIELD) {
                flow(front, x, y + FIELD, 2.02F, 16 - y - FIELD);
                flow(front, x, y, 2.02F, 16 - y);
                flow(front, x + FIELD, y, 2.02F, 16 - y);
                flow(front, x + FIELD, y + FIELD, 2.02F, 16 - y - FIELD);
            }
        }
        if (lit) {
            VertexConsumer lick = opaque(star ? STAR_LICK : LICK);
            for (float z : new float[] {2.6F, 13.4F}) {
                lick(lick, 2, 14, z);
                lick(lick, 14, 2, z);
            }
        }
    }

    /**
     * Draws one corner of a field of the river.
     *
     * @param target target of the corners
     * @param x place from the left
     * @param y height
     * @param z depth
     * @param row row in the texture in pixels
     */
    private void flow(VertexConsumer target, float x, float y, float z, float row) {
        corner(target, x, y, z, x / 16, row / 16, opaque(mix(0, WHITE, brightness(x, y, z))), true, Direction.UP);
    }

    /**
     * Gives how bright the river is at a place.
     *
     * @param x place from the left
     * @param y height
     * @param z depth
     * @return brightness from 0 to 1
     */
    private float brightness(float x, float y, float z) {
        return 1;
    }

    /**
     * Draws one side of the low flames on the river.
     *
     * @param target target of the corners
     * @param left left end as seen from the side it shows
     * @param right right end
     * @param z depth
     */
    private void lick(VertexConsumer target, float left, float right, float z) {
        corner(target, left, 8.9F, z, left / 16, 13 / 16F, opaque(WHITE), true, Direction.UP);
        corner(target, left, 5.9F, z, left / 16, 1, opaque(WHITE), true, Direction.UP);
        corner(target, right, 5.9F, z, right / 16, 1, opaque(WHITE), true, Direction.UP);
        corner(target, right, 8.9F, z, right / 16, 13 / 16F, opaque(WHITE), true, Direction.UP);
    }

    /**
     * Draws the pan on its chains, turned around the axle that runs from front to back.
     *
     * @param angle angle to the right in radians
     * @param hot whether the fire has heated the pan
     */
    private void pan(float angle, boolean hot) {
        VertexConsumer chain = opaque(CHAIN);
        for (float z : new float[] {3.15F, 12.35F}) {
            box(chain, 7.75F, rim + HOOP + 0.8F, z, 8.25F, 14.7F, z + 0.5F, opaque(WHITE), false, ALL);
        }
        pose.pushPose();
        pose.translate(8, rim + HOOP, 0);
        pose.mulPose(Axis.ZP.rotation(angle));
        pose.translate(-8, -RAISED - HOOP, 0);
        model(hot ? HOT_PAN : PAN);
        pose.popPose();
    }

    /**
     * Draws the four ores that fall into the pan and burn there.
     *
     * @param run what the forge does
     * @param time point in the run, 0 to 1
     */
    private void ores(MachineRun run, float time) {
        float left = ThrownItems.left(time);
        for (int ore = 0; ore < ORES.length; ore++) {
            float fall = ThrownItems.flight(time, ore);
            if (left <= 0 || fall <= 0) {
                continue;
            }
            boolean second = run.secondary() != Items.AIR && ore % 2 == 1;
            pose.pushPose();
            pose.translate(16 - ORES[ore][0], rim - 1.6F + ORES[ore][2] + (19 - rim) * (1 - fall * fall),
                    ORES[ore][1]);
            pose.mulPose(Axis.YP.rotation(1.3F * ore + 0.4F));
            pose.mulPose(Axis.XP.rotationDegrees(90));
            pose.scale(ORE_SIZE * left, ORE_SIZE * left, ORE_SIZE * left);
            item(new ItemStack(second ? run.secondary() : run.primary()), light);
            pose.popPose();
        }
    }

    /**
     * Draws the level surface of the melt in the pan.
     *
     * @param color colours of the melt
     * @param full share of the melt that is in the pan, 0 to 1
     * @param tipped whether the pan is tipped
     */
    private void melt(MeltColor color, float full, boolean tipped) {
        if (full <= 0.03F) {
            return;
        }
        float level = tipped ? Math.min(rim - 0.5F, lipHeight() + 0.1F) : rim - 2 + 1.5F * full;
        float size = tipped ? 4.3F : 3 + 1.1F * full;
        VertexConsumer melt = opaque(MELT);
        VertexConsumer shine = clear(MELT_SHINE);
        for (int z = 3; z < 13; z++) {
            float away = Math.abs(z - 7.5F);
            float half = Math.min(size, size / 0.72F - away);
            if (away >= size || half <= 0) {
                continue;
            }
            float from = Mth.floor(7.5F - half) + 1;
            float to = 16 - from;
            if (tipped) {
                from = Math.max(from, 10.5F - 8 * full);
                to = Math.min(to, lip());
            }
            if (from < to) {
                surface(melt, from, z, to, z + 1, level, opaque(color.melt()));
                surface(shine, from, z, to, z + 1, level, opaque(color.hot()));
            }
        }
        glow(8, level + 0.4F, 8, 4, 0.25F, color.hot());
    }

    /**
     * Gives the place of the lip the melt runs over.
     *
     * @return place from the left
     */
    private float lip() {
        return 8 + 5 * cos - HOOP * sin;
    }

    /**
     * Gives the height of the lip the melt runs over.
     *
     * @return height
     */
    private float lipHeight() {
        return rim + HOOP - 5 * sin - HOOP * cos;
    }

    /**
     * Draws the jet from the pan into the launder and what runs out of the right wall.
     *
     * @param color colours of the melt
     * @param late whether the byproduct runs, which leaves through the lower hole
     * @param jet whether the pan still pours
     */
    private void pour(MeltColor color, boolean late, boolean jet) {
        float x = lip() - 0.3F;
        float y = lipHeight();
        for (int step = 0; jet && step < 6; step++) {
            float from = step / 6F;
            float to = (step + 1) / 6F;
            stream(Mth.lerp(from, x, 13.5F), y - (y - 7.3F) * to * to - 0.1F, 7.2F, Mth.lerp(to, x, 13.5F) + 0.02F,
                    y - (y - 7.3F) * from * from + 0.3F, 8.8F, color);
        }
        if (late) {
            stream(14, 4.05F, 7.05F, 16.02F, 4.6F, 8.95F, color);
            glow(16.3F, 4.5F, 8, 3, 0.4F, color.melt());
        } else {
            stream(13.1F, 7.05F, 7.05F, 16.02F, 7.5F, 8.95F, color);
            glow(16.3F, 8, 8, 4, 0.5F, color.melt());
        }
    }

    /**
     * Draws the nether star with its light.
     *
     * @param x place of its middle from the left
     * @param y height of its middle
     * @param z depth of its middle
     * @param roll angle around the axis to the back in radians
     */
    private void star(float x, float y, float z, float roll) {
        ItemStack star = new ItemStack(Items.NETHER_STAR);
        star.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
        pose.pushPose();
        pose.translate(16 - x, y, z);
        pose.mulPose(Axis.ZP.rotation(roll));
        pose.scale(STAR_SIZE, STAR_SIZE, STAR_SIZE);
        item(star, LightTexture.FULL_BRIGHT);
        pose.popPose();
        glow(x, y, z - 0.2F, 2.6F, 0.3F, STAR_LIGHT);
    }
}
