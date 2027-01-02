package de.wirezat.realisticores.client.machine;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexConsumer;
import de.wirezat.realisticores.machine.MachineRun;
import java.util.Optional;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import org.joml.Matrix4f;

/** The slot of the nether star in the window of the phlegethon forge, with the grate that holds the star. */
public final class StarCage {
    static final int SPARK = 0xFFE3D6;
    private static final ResourceLocation STAR = ResourceLocation.withDefaultNamespace("textures/item/nether_star.png");
    private static final int X = 67;
    private static final int Y = 57;
    private static final int ICON = 16;
    private static final int LENGTH = 18;
    private static final float HINT = 0.35F;
    private static final int HEIGHT = 60;
    private static final int FRAME = 0xFF5C0C12;
    private static final int HOT_FRAME = 0xFFC0301A;
    private static final int BARS = 0xFF7A1218;
    private static final int HOT_BARS = 0xFFE8431C;
    private static final float SIZE = 0.85F;
    private static final float MIDDLE = 8.5F;
    private static final int SHADE = 0x142C4C;
    private static final int LIGHT_SHADE = 0x1C3F66;
    private static final int ABOVE = 38;
    private static final int SURFACE = 9;
    private static final int BELOW = 15;
    private static final int LEFT = 5;
    private static final int WIDTH = 60;
    private static final int SPARKS = 4;
    private static final int CLOCK = 1_000_000;

    private StarCage() {
    }

    /**
     * Draws the star behind its bars or on its way through the forge, or a pale star in the empty slot.
     *
     * @param graphics graphics to draw with
     * @param left left edge of the window
     * @param top top edge of the window
     * @param run what the forge does
     * @param star how the moving star looks, empty if it hangs still
     * @param lit whether fuel burns
     */
    static void draw(GuiGraphics graphics, int left, int top, MachineRun run, Optional<StarPose> star, boolean lit) {
        int x = left + X;
        int y = top + Y;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, HEIGHT);
        if (star.isPresent()) {
            star.get().lit = lit ? 1 : 0;
            living(graphics, x, y, star.get());
        } else {
            RenderSystem.enableBlend();
            graphics.setColor(1, 1, 1, run.star() ? 1 : HINT);
            graphics.blit(STAR, x, y, 0, 0, ICON, ICON, ICON, ICON);
            graphics.setColor(1, 1, 1, 1);
            RenderSystem.disableBlend();
        }
        if (run.star()) {
            float seconds = Util.getMillis() % CLOCK / 1000F;
            float heat = Math.max(lit ? 1 : 0, charge(run, star, seconds));
            int moved = x + star.map(pose -> Math.round(pose.bars * 0.45F)).orElse(0);
            bars(graphics, moved, y, MachineRenderer.opaque(MachineRenderer.mix(FRAME, HOT_FRAME, heat)), -1, ICON);
            bars(graphics, moved, y, MachineRenderer.opaque(MachineRenderer.mix(BARS, HOT_BARS, heat)), 4, 11);
            if (run.powered()) {
                for (float[] spark : sparks(seconds)) {
                    dot(graphics, moved - 1 + Math.round((spark[0] - 3) * 1.8F),
                            y + ICON - Math.round((spark[1] - 1) * 2.2F), SPARK);
                }
            }
        }
        graphics.pose().popPose();
    }

    /**
     * Gives how bright the redstone signal makes the grate.
     *
     * @param run what the forge does
     * @param star how the moving star looks, empty if it hangs still or there is none
     * @param seconds a running time
     * @return 0 without a signal to 1 during a shock
     */
    static float charge(MachineRun run, Optional<StarPose> star, float seconds) {
        if (star.isPresent() && star.get().volt > 0) {
            return 1;
        }
        return run.powered() ? 0.45F + 0.35F * (float) StarMotion.noise(Math.floor(seconds * 8), 3) : 0;
    }

    /**
     * Lets sparks jump about on the bars of the charged grate.
     *
     * @param seconds a running time
     * @return places from the left and heights in block pixels
     */
    static float[][] sparks(float seconds) {
        float[][] sparks = new float[SPARKS][];
        for (int i = 0; i < SPARKS; i++) {
            double n = Math.floor(seconds * 7 + i * 0.25);
            double first = StarMotion.noise(n, i + 1);
            double second = StarMotion.noise(i + 5, n);
            sparks[i] = i % 2 == 1 ? new float[] {4 + 2 * (int) (first * 5), (float) (1.5 + second * 6)}
                    : new float[] {(float) (3.5 + first * 9), 2.7F + 2 * (int) (second * 3)};
        }
        return sparks;
    }

    /**
     * Draws the moving star and everything that flies around it.
     *
     * @param graphics graphics to draw with
     * @param x left edge of the slot
     * @param y top edge of the slot
     * @param star how the star looks
     */
    private static void living(GuiGraphics graphics, int x, int y, StarPose star) {
        if (star.spray != null) {
            for (StarPose.Bit drop : star.spray.drops()) {
                dot(graphics, x + star.spray.window() + 8 + drop.x() * 3.4F,
                        y - 4 + drop.y() * 0.9F - drop.height() * 3, StarBody.drop(star, drop.color()));
            }
        }
        if (star.win != null) {
            outside(graphics, x, y, star);
            return;
        }
        if (!star.hidden) {
            graphics.enableScissor(x - 1, y - 1, x - 1 + LENGTH, y - 1 + LENGTH);
            if (star.lit > 0) {
                shade(graphics, x, y, star);
            }
            body(graphics, x + star.slot[0], y + star.slot[1], star, SIZE, 1);
            graphics.disableScissor();
        }
        for (StarPose.Bit bit : star.bits) {
            dot(graphics, x + 8 + bit.x() + star.slot[0], y + 8 + bit.y() + star.slot[1], bit.color());
        }
    }

    /**
     * Draws the star on the river, half see-through below the surface, or in the pan, cut off at its bottom.
     *
     * @param graphics graphics to draw with
     * @param x left edge of the slot
     * @param y top edge of the slot
     * @param star how the star looks
     */
    private static void outside(GuiGraphics graphics, int x, int y, StarPose star) {
        float placeX = x + star.win[0];
        float placeY = y + star.win[1];
        float floor = star.win[3];
        int surface = floor > 0 ? y - Y + (int) floor : y - SURFACE;
        graphics.enableScissor(x - LEFT, y - ABOVE, x - LEFT + WIDTH, surface);
        body(graphics, placeX, placeY, star, star.win[2], 1);
        graphics.disableScissor();
        if (floor == 0) {
            graphics.enableScissor(x - LEFT, surface, x - LEFT + WIDTH, y + BELOW);
            body(graphics, placeX, placeY, star, star.win[2], 0.5F);
            graphics.disableScissor();
        }
        for (StarPose.Bit bit : star.bits) {
            dot(graphics, placeX + 8 + bit.x(), placeY + 4 + bit.y() - bit.height() * 3, bit.color());
        }
    }

    /**
     * Draws the star itself.
     *
     * @param graphics graphics to draw with
     * @param x left edge of its texture
     * @param y top edge of its texture
     * @param star how the star looks
     * @param size size compared to the texture
     * @param alpha how solid it is, 0 to 1
     */
    private static void body(GuiGraphics graphics, float x, float y, StarPose star, float size, float alpha) {
        float scale = (1 - 0.4F * star.deep) * star.size * size;
        int solid = Math.round(255 * alpha * (1 - star.deep)) << 24;
        int eyes = Math.round(255 * alpha * (1 - star.deep * star.deep * star.deep)) << 24;
        Matrix4f place = graphics.pose().last().pose();
        graphics.drawManaged(() -> {
            VertexConsumer target = graphics.bufferSource().getBuffer(RenderType.gui());
            StarBody.draw(star, (piece, right, down, argb, layer) -> {
                int color = argb & 0xFFFFFF | (layer == StarBody.Layer.EYES ? eyes : solid);
                for (int corner = 0; corner < 4; corner++) {
                    target.addVertex(place, x + MIDDLE + right[corner] * scale, y + MIDDLE + down[corner] * scale, 0)
                            .setColor(color);
                }
            });
        });
    }

    /**
     * Darkens the fire behind the star.
     *
     * @param graphics graphics to draw with
     * @param x left edge of the slot
     * @param y top edge of the slot
     * @param star how the star looks
     */
    private static void shade(GuiGraphics graphics, int x, int y, StarPose star) {
        graphics.drawManaged(() -> {
            for (int row = -1; row < LENGTH - 1; row++) {
                for (int column = -1; column < LENGTH - 1; column++) {
                    float dark = StarBody.shadow(Math.hypot(column - 8 - star.x * 0.5 - star.slot[0],
                            row - 8 - star.y * 0.5 - star.slot[1]));
                    int alpha = Math.round(Math.round(dark * 5) / 5F * 0.8F * 255);
                    int color = (column * 3 + row * 5) % 7 < 2 ? LIGHT_SHADE : SHADE;
                    graphics.fill(x + column, y + row, x + column + 1, y + row + 1, alpha << 24 | color);
                }
            }
        });
    }

    /**
     * Draws one pixel.
     *
     * @param graphics graphics to draw with
     * @param x column in the window
     * @param y row in the window
     * @param color colour as 0xRRGGBB
     */
    private static void dot(GuiGraphics graphics, float x, float y, int color) {
        int column = Math.round(x);
        int row = Math.round(y);
        graphics.fill(column, row, column + 1, row + 1, 0xFF000000 | color);
    }

    /**
     * Draws two bars across and two upright ones.
     *
     * @param graphics graphics to draw with
     * @param x left edge of the slot
     * @param y top edge of the slot
     * @param color colour as 0xAARRGGBB
     * @param places distances of the bars from the edge in pixels
     */
    private static void bars(GuiGraphics graphics, int x, int y, int color, int... places) {
        for (int at : places) {
            graphics.fill(x - 1, y + at, x - 1 + LENGTH, y + at + 1, color);
            graphics.fill(x + at, y - 1, x + at + 1, y - 1 + LENGTH, color);
        }
    }
}
