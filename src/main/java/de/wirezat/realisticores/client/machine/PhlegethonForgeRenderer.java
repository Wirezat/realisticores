package de.wirezat.realisticores.client.machine;

import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.machine.MeltColor;
import de.wirezat.realisticores.smelter.SmelterBlockEntity;
import java.util.Optional;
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
    private static final ResourceLocation BARS = part("phlegethon_grate");
    private static final ResourceLocation HOT_BARS = part("phlegethon_grate_hot");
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
    private static final float STAR_PIXEL = 0.29F;
    private static final float STAR_SHADOW = 0.8F;
    private static final float DROP = 0.17F;
    private static final float SPARK = 0.15F;
    private static final int SHOCK_LIGHT = 0xFF7A5C;
    private static final int SPARK_LIGHT = 0xFF3A24;
    private static final int COLD_TINT = 0x8645DB;
    private static final float STAR_SIZE = 4.64F;
    private static final float ORE_SIZE = 3.8F;
    private static final float[][] ORES = {{5.9F, 6.6F, 0}, {10.1F, 6.6F, 0}, {8, 9.8F, 0.3F}, {8, 7.4F, 1.3F}};

    private float rim;
    private float sin;
    private float cos;
    private StarPose star;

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
        star = Stars.of(machine, machine.getLevel().getGameTime())
                .map(mind -> mind.pose(run, time, partialTick)).orElse(null);
        river(run.star(), lit);
        model(lit ? HOT_GRATE : GRATE);
        bars(run, lit);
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
        if (star != null) {
            star.lit = lit ? 1 : 0;
            livingStar();
        } else if (run.star()) {
            stillStar();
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
                flow(top, x + FIELD, SURFACE, z, 16 - z, 1);
                flow(top, x + FIELD, SURFACE, z + FIELD, 16 - z - FIELD, 1);
                flow(top, x, SURFACE, z + FIELD, 16 - z - FIELD, 1);
                flow(top, x, SURFACE, z, 16 - z, 1);
            }
        }
        VertexConsumer front = opaque(part("phlegethon_river" + (star ? "_star_front" : "") + heat));
        for (int x = 2; x < 14; x++) {
            for (int y = 0; y < SURFACE; y++) {
                flow(front, x, y + 1, 2.02F, 15 - y, brightness(x, y + 1, lit));
                flow(front, x, y, 2.02F, 16 - y, brightness(x, y, lit));
                flow(front, x + 1, y, 2.02F, 16 - y, brightness(x + 1, y, lit));
                flow(front, x + 1, y + 1, 2.02F, 15 - y, brightness(x + 1, y + 1, lit));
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
     * Draws the bars of the grate, which glow with the fire or a redstone signal and move when the star hits them.
     *
     * @param run what the forge does
     * @param lit whether fuel burns
     */
    private void bars(MachineRun run, boolean lit) {
        float charge = StarCage.charge(run, Optional.ofNullable(star), seconds);
        float heat = Math.max(lit ? 1 : 0, charge);
        VertexConsumer target = opaque(heat > 0 ? HOT_BARS : BARS);
        int tint = opaque(heat > 0 ? mix(COLD_TINT, WHITE, heat) : WHITE);
        float shift = star == null ? 0 : star.bars * 0.12F;
        float push = star == null ? 0 : star.push;
        for (int bar = 4; bar <= 12; bar += 2) {
            float x = bar + shift;
            box(target, x - 0.2F, 1, 0.5F - push, x + 0.2F, bar == 4 || bar == 12 ? 8 : 9, 0.9F - push, tint,
                    charge > 0, ALL);
        }
        for (float y = 2.5F; y < 7; y += 2) {
            for (int x = 3; x < 13; x += 5) {
                box(target, x, y, 0.51F - push, x + 5, y + 0.4F, 0.89F - push, tint, charge > 0, ALL);
            }
        }
        if (run.powered() && run.star()) {
            for (float[] spark : StarCage.sparks(seconds)) {
                glow(spark[0], spark[1], 0.3F, 1.3F, 0.6F, SPARK_LIGHT);
                dot(opaque(BLANK), spark[0], spark[1], 0.35F, 0.14F, StarCage.SPARK);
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
     * @param brightness brightness from 0 to 1
     */
    private void flow(VertexConsumer target, float x, float y, float z, float row, float brightness) {
        corner(target, x, y, z, x / 16, row / 16, opaque(mix(0, WHITE, brightness)), true, Direction.UP);
    }

    /**
     * Gives how bright the front of the river is behind the star.
     *
     * @param x place from the left
     * @param y height
     * @param lit whether fuel burns
     * @return brightness from 0 to 1
     */
    private float brightness(float x, float y, boolean lit) {
        if (star == null || !lit) {
            return 1;
        }
        return 1 - STAR_SHADOW * StarBody.shadow(Math.hypot(x - star.at[0], y - star.at[1]) / STAR_PIXEL);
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

    /** Draws a nether star that hangs still, with its light. */
    private void stillStar() {
        ItemStack stack = new ItemStack(Items.NETHER_STAR);
        stack.set(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, false);
        pose.pushPose();
        pose.translate(9, 3.7F, 1.3F);
        pose.scale(STAR_SIZE, STAR_SIZE, STAR_SIZE);
        item(stack, LightTexture.FULL_BRIGHT);
        pose.popPose();
        glow(7, 3.7F, 1.1F, 2.6F, 0.3F, STAR_LIGHT);
    }

    /** Draws the moving star with its light and everything that flies around it. */
    private void livingStar() {
        VertexConsumer target = opaque(BLANK);
        if (star.spray != null) {
            for (StarPose.Bit drop : star.spray.drops()) {
                float x = star.spray.x() + drop.x();
                float z = star.spray.z() + drop.y();
                if (x > 2.1F && x < 13.9F && z > 2.1F && z < 13.9F) {
                    dot(target, x, SURFACE + 0.05F + drop.height(), z, DROP, StarBody.drop(star, drop.color()));
                }
            }
        }
        if (!star.hidden) {
            StarBody.draw(star, this::starPixel);
            float[] middle = world(star.x, star.y, -0.5F);
            if (star.volt > 0) {
                glow(middle[0], middle[1], middle[2], 8, 0.4F * star.volt, SHOCK_LIGHT);
            }
            glow(middle[0], middle[1], middle[2], 2.6F + 2 * star.hot, (0.22F + 0.2F * star.hot) * (1 - star.dim)
                    * (1 - 0.7F * star.soot) * (1 - star.deep) * (1 - 0.75F * star.lit), STAR_LIGHT);
        }
        for (StarPose.Bit bit : star.bits) {
            float[] place = star.surface ? new float[] {star.at[0] + bit.x() * STAR_PIXEL * star.size,
                star.at[1] - bit.y() * STAR_PIXEL * star.size, 1.92F} : world(bit.x(), bit.y(), -bit.height());
            dot(target, place[0], place[1], place[2], SPARK, bit.color());
        }
    }

    /**
     * Draws a tiny glowing cube.
     *
     * @param target target of the corners
     * @param x place of its middle from the left
     * @param y height of its middle
     * @param z depth of its middle
     * @param half half of its edge length
     * @param color colour as 0xRRGGBB
     */
    private void dot(VertexConsumer target, float x, float y, float z, float half, int color) {
        box(target, x - half, y - half, z - half, x + half, y + half, z + half, opaque(color), true, ALL);
    }

    /**
     * Draws one pixel of the star: flat for its dark edge and its eyes, as a thin box for its body.
     *
     * @param piece number of the piece it belongs to, 0 for the core
     * @param x distances of its corners from the middle of the star to the right in pixels of the texture
     * @param y distances downwards
     * @param argb colour as 0xAARRGGBB
     * @param layer what it is part of
     */
    private void starPixel(int piece, float[] x, float[] y, int argb, StarBody.Layer layer) {
        VertexConsumer target = opaque(BLANK);
        if (layer != StarBody.Layer.BODY) {
            float depth = layer == StarBody.Layer.EDGE ? 0.36F : -0.34F;
            for (int corner = 0; corner < 4; corner++) {
                starCorner(target, x[corner], y[corner], depth, argb);
            }
            return;
        }
        float half = piece == 0 ? 0.3F : 0.21F - 0.004F * piece;
        int side = opaque(mix(0, argb & WHITE, 0.85F));
        for (int corner = 0; corner < 4; corner++) {
            starCorner(target, x[corner], y[corner], -half, argb);
        }
        for (int corner = 3; corner >= 0; corner--) {
            starCorner(target, x[corner], y[corner], half, side);
        }
        for (int corner = 0; corner < 4; corner++) {
            int next = (corner + 1) % 4;
            starCorner(target, x[corner], y[corner], half, side);
            starCorner(target, x[next], y[next], half, side);
            starCorner(target, x[next], y[next], -half, side);
            starCorner(target, x[corner], y[corner], -half, side);
        }
    }

    /**
     * Draws one corner of the star.
     *
     * @param target target of the corners
     * @param x distance from the middle of the star to the right in pixels of its texture
     * @param y distance downwards
     * @param depth distance behind the middle in block pixels
     * @param argb colour as 0xAARRGGBB
     */
    private void starCorner(VertexConsumer target, float x, float y, float depth, int argb) {
        float[] place = world(x, y, depth);
        corner(target, place[0], place[1], place[2], 0.5F, 0.5F, argb, true, Direction.UP);
    }

    /**
     * Gives where in the block a point of the star is, as it lies and turns.
     *
     * @param x distance from the middle of the star to the right in pixels of its texture
     * @param y distance downwards
     * @param depth distance behind the middle in block pixels
     * @return place from the left, height and depth
     */
    private float[] world(float x, float y, float depth) {
        float scale = STAR_PIXEL * star.size;
        float right = x * scale;
        float up = -y * scale;
        float back = up * Mth.sin(star.lie) + depth * Mth.cos(star.lie);
        float high = up * Mth.cos(star.lie) - depth * Mth.sin(star.lie);
        return new float[] {star.at[0] + right * Mth.cos(star.yaw) - back * Mth.sin(star.yaw), star.at[1] + high,
            star.at[2] + right * Mth.sin(star.yaw) + back * Mth.cos(star.yaw)};
    }
}
