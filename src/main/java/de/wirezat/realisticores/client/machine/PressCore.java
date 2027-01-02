package de.wirezat.realisticores.client.machine;

import com.mojang.blaze3d.vertex.PoseStack;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.machine.MeltColor;
import java.util.Arrays;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;

/** Shows the pressed items and the diamonds growing in them in the window of the crystal press. */
final class PressCore {
    private static final float GONE = 0.985F;
    private static final float CENTER_X = 29.5F;
    private static final float CENTER_Y = 27.5F;
    private static final int LEFT = 7;
    private static final int RIGHT = 83;
    private static final int BELT = 44;
    private static final int DARK = 0x1D1B20;
    private static final int HEAP = 3;
    private static final int HEIGHT = 90;
    private static final int LAYER = 15;
    private static final float SEED_GONE = 0.92F;
    private static final int[] GEM = {0x1F9A98, 0x36CFC4, 0x7FF0E2, 0xC8FFF6};
    private static final float[][] GEMS = {{-2.4F, 2.3F}, {2.4F, 2.3F}, {0, -2.3F}};

    private final int[] picture;
    private final int[] front;
    private final float half;
    private final float grown;
    private final float chipped;
    private final boolean many;
    private final boolean seeded;

    /**
     * Prepares the block for one picture.
     *
     * @param picture pixels to paint on as 0xRRGGBB, row by row
     * @param front pixels in front of the items as 0xAARRGGBB, 0 where the items show
     * @param done share of the pressing that is done, 0 to 1
     * @param many whether the run yields a heap of diamonds
     * @param seeded whether a seed crystal is at work
     */
    private PressCore(int[] picture, int[] front, float done, boolean many, boolean seeded) {
        this.picture = picture;
        this.front = front;
        this.half = half(done);
        this.grown = grown(done);
        this.chipped = MachineRenderer.part(done, 0.6F, 1);
        this.many = many;
        this.seeded = seeded;
    }

    /**
     * Gives how much of the pressing is done.
     *
     * @param t point in the motion of the press, 0 to 1
     * @return share from 0 to 1
     */
    private static float done(float t) {
        return Mth.clamp((t - 0.13F) / 0.67F, 0, 1);
    }

    /**
     * Gives half the size of the block.
     *
     * @param done share of the pressing that is done, 0 to 1
     * @return size in pixels
     */
    private static float half(float done) {
        return 11.5F - 6.5F * done;
    }

    /**
     * Gives how much of the block is diamond.
     *
     * @param done share of the pressing that is done, 0 to 1
     * @return share from 0 to 1
     */
    private static float grown(float done) {
        return Mth.clamp((done - 0.15F) / 0.8F, 0, 1);
    }

    /**
     * Gives how strongly the block glows.
     *
     * @param t point in the motion of the press, 0 to 1
     * @return strength from 0 to 1
     */
    private static float heat(float t) {
        return MachineRenderer.part(t, 0.13F, 0.36F) - MachineRenderer.part(t, 0.83F, 0.93F);
    }

    /**
     * Gives the colour of the heat.
     *
     * @param color colours of the catalyst
     * @return colour as 0xRRGGBB
     */
    private static int hot(MeltColor color) {
        return MachineRenderer.mix(color.melt(), color.hot(), 0.5F);
    }

    /**
     * Gives the column of the middle of the block.
     *
     * @param t point in the motion of the press, 0 to 1
     * @return column in the picture
     */
    private static float middle(float t) {
        return CENTER_X + 57 * Math.max(0, (t - 0.93F) / 0.055F) - 35 * (1 - Math.min(1, t / 0.055F));
    }

    /**
     * Gives the row of the middle of the block.
     *
     * @param t point in the motion of the press, 0 to 1
     * @param many whether the run yields a heap of diamonds
     * @return row in the picture
     */
    private static float height(float t, boolean many) {
        float sunk = MachineRenderer.part(t, 0.88F, 0.93F) + 1 - MachineRenderer.part(t, 0.06F, 0.1F);
        float ground = t < 0.5F ? BELT - half(done(t)) : many ? 39 : 38;
        return Math.min(CENTER_Y + 14 * sunk, ground);
    }

    /**
     * Tells whether a run yields a heap of diamonds.
     *
     * @param run what the press does
     * @return true from three diamonds on
     */
    static boolean many(MachineRun run) {
        return run.crystals() >= HEAP;
    }

    /**
     * Draws the pressed items, the diamond growing over them, the seed crystal and the catalyst on the picture.
     *
     * @param graphics graphics to draw with
     * @param left left edge of the window
     * @param top top edge of the window
     * @param picture picture of the press, already drawn
     * @param run what the press does
     * @param time point in the motion of the press, 0 to 1
     */
    static void draw(GuiGraphics graphics, int left, int top, MachinePicture picture, MachineRun run, float time) {
        float t = MachinePicture.frame(time) / (float) MachinePicture.FRAMES;
        float done = done(t);
        float grown = grown(done);
        if (grown == 1) {
            return;
        }
        int pictureLeft = left + MachineLayout.PRESS.pictureX();
        int pictureTop = top + MachineLayout.PRESS.pictureY();
        float x = pictureLeft + middle(t) + 0.5F;
        float y = pictureTop + height(t, many(run)) + 0.5F;
        float half = half(done);
        int veil = Math.round(255 * 0.28F * heat(t)) << 24 | hot(MeltColor.of(run.tint()));
        float brightness = MachinePicture.brightness(run);
        PoseStack pose = graphics.pose();
        Vector3f edge = pose.last().pose().transformPosition(pictureLeft + LEFT, pictureTop, 0, new Vector3f());
        graphics.enableScissor((int) edge.x, (int) edge.y, (int) edge.x + RIGHT - LEFT, (int) edge.y + BELT);
        graphics.setColor(brightness, brightness, brightness, 1);
        for (int item = 0; item < 4; item++) {
            WarmItem.icon(graphics, run.primary(), x + (item % 2 - 0.5F) * half, y + (item / 2 - 0.5F) * half, HEIGHT,
                    half, veil);
        }
        boolean seeded = run.seed() != Items.AIR;
        float rest = half * (1 - MachineRenderer.part(t, 0.16F, 0.36F));
        if (rest > 0) {
            WarmItem.icon(graphics, run.tint(), x, y, HEIGHT + (seeded ? 3 : 1) * LAYER, rest, veil);
        }
        pose.pushPose();
        pose.translate(0, 0, HEIGHT + 2 * LAYER);
        picture.front(graphics, pictureLeft, pictureTop);
        pose.popPose();
        if (seeded && grown < SEED_GONE) {
            WarmItem.icon(graphics, run.seed(), x, y, HEIGHT + 2.5F * LAYER, half, veil);
        }
        graphics.setColor(1, 1, 1, 1);
        graphics.disableScissor();
    }

    /**
     * Paints the block and the sparks around it.
     *
     * @param picture pixels to paint on as 0xRRGGBB, row by row
     * @param front pixels in front of the items as 0xAARRGGBB, 0 where the items show
     * @param t point in the motion of the press, 0 to 1
     * @param many whether the run yields a heap of diamonds
     * @param seeded whether a seed crystal is at work
     * @param color colours of the heat
     * @param clock number of the picture, counted by time
     */
    static void paint(int[] picture, int[] front, float t, boolean many, boolean seeded, MeltColor color, int clock) {
        Arrays.fill(front, 0);
        if (t > GONE) {
            return;
        }
        float done = done(t);
        PressCore core = new PressCore(picture, front, done, many, seeded);
        if (done > 0 && done < 1) {
            core.sparks(hot(color), clock);
        }
        core.block(t, heat(t), hot(color));
    }

    /**
     * Paints the dark block behind the items and in front of them what is diamond or no longer part of the block.
     *
     * @param t point in the motion of the press, 0 to 1
     * @param heat strength of the heat, 0 to 1
     * @param hot colour of the heat as 0xRRGGBB
     */
    private void block(float t, float heat, int hot) {
        float middle = middle(t);
        float height = height(t, many);
        float reach = half + (many && chipped == 1 ? 0.4F : 0);
        for (int y = Math.max(0, Mth.floor(height - half - 2)); y < BELT; y++) {
            for (int x = Math.max(LEFT, Mth.floor(middle - half - 2)); x <= middle + half + 2 && x < RIGHT; x++) {
                float dx = x - middle;
                float dy = y - height;
                if (Math.max(Math.abs(dx), Math.abs(dy)) > reach) {
                    continue;
                }
                int pixel = y * MachineSheets.WIDTH + x;
                int color = color(dx, dy);
                if (color >= 0) {
                    picture[pixel] = MachineRenderer.mix(color, hot, heat * (grown == 1 ? 0.15F : 0.28F));
                }
                if (color != DARK) {
                    front[pixel] = MachineRenderer.opaque(picture[pixel]);
                }
            }
        }
    }

    /**
     * Gives the colour of a spot of the block.
     *
     * @param dx distance from its middle to the right
     * @param dy distance from its middle downwards
     * @return colour as 0xRRGGBB, the dark ground where the items show, -1 where the block is chipped off
     */
    private int color(float dx, float dy) {
        float gemX = dx;
        float gemY = dy;
        if (many) {
            float best = Float.MAX_VALUE;
            for (float[] gem : GEMS) {
                float distance = Math.abs(dx - gem[0]) + Math.abs(dy - gem[1]);
                if (distance < best) {
                    best = distance;
                    gemX = dx - gem[0];
                    gemY = dy - gem[1];
                }
            }
            if (best > 2.75F + (1 - chipped) * 14) {
                return -1;
            }
        } else if (Math.abs(dx) + Math.abs(dy) > half * (2 - 0.75F * chipped)) {
            return -1;
        }
        if (grown == 1) {
            return GEM[gemX + gemY < -1.5F ? 3 : gemY < 0 ? 2 : gemX < 0.6F ? 1 : 0];
        }
        return pressed(Mth.clamp(dx / half, -1, 0.99F), Mth.clamp(dy / half, -1, 0.99F));
    }

    /**
     * Gives the colour of a spot that may have turned into diamond.
     *
     * @param u place from the left to the right, -1 to 1
     * @param v place from the top to the bottom, -1 to 1
     * @return colour as 0xRRGGBB, the dark ground where it has not turned
     */
    private int pressed(float u, float v) {
        int i = Mth.floor((u + 1) * 5);
        int j = Mth.floor((v + 1) * 5);
        double grain = Mth.frac(Math.sin((i + 3) * 12.9 + (j + 11) * 78.2) * 43758.5);
        double turned = seeded ? Math.max(Math.abs(u), Math.abs(v)) * 0.8 + grain * 0.2 : grain;
        return turned < grown ? GEM[u + v < -0.4F ? 2 : v < 0 || u < 0.1F ? 1 : 0] : DARK;
    }

    /**
     * Paints sparks between the pistons.
     *
     * @param hot colour of the sparks as 0xRRGGBB, in the end they are diamond blue
     * @param clock number of the picture, counted by time
     */
    private void sparks(int hot, int clock) {
        for (int y = 0; y < BELT; y++) {
            for (int x = LEFT; x < 2 * CENTER_X - LEFT; x++) {
                float dx = Math.abs(x - CENTER_X);
                float dy = Math.abs(y - CENTER_Y);
                float depth = Math.max(dx, dy) - half;
                if (depth > 0 && depth < 7 && Math.min(dx, dy) > Math.min(8.5F, 4.6F + depth)
                        && grain(x, (y + clock) % 83, clock / 40) > 0.985) {
                    picture[y * MachineSheets.WIDTH + x] = grain(x, y, 9) > grown ? hot : GEM[2];
                }
            }
        }
    }

    /**
     * Gives a fixed pseudo random number of a pixel.
     *
     * @param x column
     * @param y row
     * @param pattern number of the pattern
     * @return 0 to 1
     */
    private static double grain(int x, int y, int pattern) {
        return Mth.frac(Math.sin(x * 127.1 + y * 311.7 + pattern * 74.7) * 43758.5453);
    }
}
