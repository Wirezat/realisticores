package de.wirezat.realisticores.client.machine;

import com.mojang.blaze3d.systems.RenderSystem;
import de.wirezat.realisticores.machine.MachineRun;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** The slot of the nether star in the window of the phlegethon forge, with the grate that holds the star. */
public final class StarCage {
    private static final ResourceLocation STAR = ResourceLocation.withDefaultNamespace("textures/item/nether_star.png");
    private static final int X = 71;
    private static final int Y = 55;
    private static final int ICON = 16;
    private static final int LENGTH = 18;
    private static final float HINT = 0.35F;
    private static final int HEIGHT = 60;
    private static final int FRAME = 0xFF5C0C12;
    private static final int HOT_FRAME = 0xFFC0301A;
    private static final int BARS = 0xFF7A1218;
    private static final int HOT_BARS = 0xFFE8431C;

    private StarCage() {
    }

    /**
     * Draws the star behind its bars, or a pale star in the empty slot.
     *
     * @param graphics graphics to draw with
     * @param left left edge of the window
     * @param top top edge of the window
     * @param run what the forge does
     * @param time point in the run, 0 to 1
     * @param lit whether fuel burns
     */
    static void draw(GuiGraphics graphics, int left, int top, MachineRun run, float time, boolean lit) {
        int x = left + X;
        int y = top + Y;
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, HEIGHT);
        RenderSystem.enableBlend();
        graphics.setColor(1, 1, 1, run.star() ? 1 : HINT);
        graphics.blit(STAR, x, y, 0, 0, ICON, ICON, ICON, ICON);
        graphics.setColor(1, 1, 1, 1);
        RenderSystem.disableBlend();
        if (run.star()) {
            bars(graphics, x, y, lit ? HOT_FRAME : FRAME, -1, ICON);
            bars(graphics, x, y, lit ? HOT_BARS : BARS, 4, 11);
        }
        graphics.pose().popPose();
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
