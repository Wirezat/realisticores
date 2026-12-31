package de.wirezat.realisticores.client.machine;

import de.wirezat.realisticores.machine.MeltColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** Paints the graphite and the diamonds growing in it into the window of the crystal press. */
final class PressCore {
    private static final float GONE = 0.985F;
    private static final float CENTER_X = 29.5F;
    private static final float CENTER_Y = 27.5F;
    private static final int LEFT = 7;
    private static final int RIGHT = 83;
    private static final int BELT = 44;
    private static final int[] COAL = {0x1D1B20, 0x2C2A31, 0x44424B};
    private static final int[] GEM = {0x1F9A98, 0x36CFC4, 0x7FF0E2, 0xC8FFF6};
    private static final float[][] GEMS = {{-2.4F, 2.3F}, {2.4F, 2.3F}, {0, -2.3F}};

    private final int[] picture;
    private final float half;
    private final float grown;
    private final float chipped;
    private final boolean many;
    private final int[] seed;

    /**
     * Prepares the block for one picture.
     *
     * @param picture pixels to paint on as 0xRRGGBB, row by row
     * @param done share of the pressing that is done, 0 to 1
     * @param many whether the run yields a heap of diamonds
     * @param seed seed crystal at work, air without one
     */
    private PressCore(int[] picture, float done, boolean many, Item seed) {
        this.picture = picture;
        this.half = 11.5F - 6.5F * done;
        this.grown = Mth.clamp((done - 0.15F) / 0.8F, 0, 1);
        this.chipped = MachineRenderer.part(done, 0.6F, 1);
        this.many = many;
        MeltColor color = MeltColor.of(seed);
        this.seed = seed == Items.AIR ? null
                : new int[] {color.melt(), color.glow(), MachineRenderer.mix(0, color.melt(), 0.78F)};
    }

    /**
     * Paints the block and the sparks around it.
     *
     * @param picture pixels to paint on as 0xRRGGBB, row by row
     * @param t point in the motion of the press, 0 to 1
     * @param many whether the run yields a heap of diamonds
     * @param seed seed crystal at work, air without one
     * @param color colours of the heat
     * @param clock number of the picture, counted by time
     */
    static void paint(int[] picture, float t, boolean many, Item seed, MeltColor color, int clock) {
        if (t > GONE) {
            return;
        }
        float done = Mth.clamp((t - 0.13F) / 0.67F, 0, 1);
        float heat = MachineRenderer.part(t, 0.13F, 0.36F) - MachineRenderer.part(t, 0.83F, 0.93F);
        int hot = MachineRenderer.mix(color.melt(), color.hot(), 0.5F);
        PressCore core = new PressCore(picture, done, many, seed);
        if (done > 0 && done < 1) {
            core.sparks(hot, clock);
        }
        core.block(t, heat, hot);
    }

    /**
     * Paints the block of graphite or the finished diamonds.
     *
     * @param t point in the motion of the press, 0 to 1
     * @param heat strength of the heat, 0 to 1
     * @param hot colour of the heat as 0xRRGGBB
     */
    private void block(float t, float heat, int hot) {
        float sunk = MachineRenderer.part(t, 0.88F, 0.93F) + 1 - MachineRenderer.part(t, 0.06F, 0.1F);
        float middle = CENTER_X + 57 * Math.max(0, (t - 0.93F) / 0.055F) - 35 * (1 - Math.min(1, t / 0.055F));
        float ground = t < 0.5F ? BELT - half : many ? 39 : 38;
        float height = Math.min(CENTER_Y + 14 * sunk, ground);
        for (int y = Math.max(0, Mth.floor(height - half - 2)); y < BELT; y++) {
            for (int x = Math.max(LEFT, Mth.floor(middle - half - 2)); x <= middle + half + 2 && x < RIGHT; x++) {
                int color = color(x - middle, y - height);
                if (color >= 0) {
                    picture[y * MachineSheets.WIDTH + x] =
                            MachineRenderer.mix(color, hot, heat * (grown == 1 ? 0.15F : 0.28F));
                }
            }
        }
    }

    /**
     * Gives the colour of a spot of the block.
     *
     * @param dx distance from its middle to the right
     * @param dy distance from its middle downwards
     * @return colour as 0xRRGGBB, -1 beside the block
     */
    private int color(float dx, float dy) {
        float gemX = dx;
        float gemY = dy;
        if (Math.max(Math.abs(dx), Math.abs(dy)) > half + (many && chipped == 1 ? 0.4F : 0)) {
            return -1;
        }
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
     * Gives the colour of graphite that turns into diamond.
     *
     * @param u place from the left to the right, -1 to 1
     * @param v place from the top to the bottom, -1 to 1
     * @return colour as 0xRRGGBB
     */
    private int pressed(float u, float v) {
        int i = Mth.floor((u + 1) * 5);
        int j = Mth.floor((v + 1) * 5);
        double grain = Mth.frac(Math.sin((i + 3) * 12.9 + (j + 11) * 78.2) * 43758.5);
        if (seed != null && grown < 0.92F && (Math.abs(u) + Math.abs(v)) * half < 3.4F) {
            return seed[(i * 7 + j * 13 + i * j * 3) % 3];
        }
        double turned = seed == null ? grain : Math.max(Math.abs(u), Math.abs(v)) * 0.8 + grain * 0.2;
        if (turned < grown) {
            return GEM[u + v < -0.4F ? 2 : v < 0 || u < 0.1F ? 1 : 0];
        }
        return COAL[grain > 0.8 || u < -0.88F || v < -0.88F ? 2 : grain > 0.4 ? 1 : 0];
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
