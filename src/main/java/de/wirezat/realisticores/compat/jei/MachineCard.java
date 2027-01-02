package de.wirezat.realisticores.compat.jei;

import de.wirezat.realisticores.client.machine.MachineLayout;
import de.wirezat.realisticores.client.machine.MachinePicture;
import de.wirezat.realisticores.client.machine.MachineWindow;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.smelter.SmelterMenu;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;

/** The part of a machine window that JEI shows, always in the middle of 10 seconds of work. */
final class MachineCard {
    static final int ORIGIN_X = 7;
    static final int ORIGIN_Y = 14;
    static final int WIDTH = 162;
    private static final int SWITCH_X = SmelterMenu.SWITCH_X - 2 - ORIGIN_X;
    private static final int SWITCH_Y = SmelterMenu.SWITCH_Y - 2 - ORIGIN_Y;
    private static final int SWITCH_HEIGHT = 22;
    private static final int PANEL = 0xFFC6C6C6;
    private static final int TEXT_HEIGHT = 10;
    private static final int RUN_TICKS = 200;
    private static final int MELTING_TICKS = 80;
    private static final int TICK_MILLIS = 50;
    private static final int FLAME = 14;
    private static final int TEXT_COLOR = 0xFF404040;

    private final IDrawable background;
    private final MachinePicture picture;
    private final MachineLayout layout;
    private final boolean smelts;

    /**
     * Creates the card.
     *
     * @param helper JEI drawing helper
     * @param machine block id of the machine
     * @param smelts whether the products have to cool after the run
     */
    MachineCard(IGuiHelper helper, String machine, boolean smelts) {
        this.smelts = smelts;
        layout = MachineLayout.of(machine);
        background = helper.createDrawable(MachineWindow.sheet(machine), ORIGIN_X, ORIGIN_Y, WIDTH,
                layout.bottom() - ORIGIN_Y);
        picture = new MachinePicture(machine, "jei");
    }

    /**
     * Gives the height of the card with the line of text below the window.
     *
     * @return height in pixels
     */
    int height() {
        return layout.bottom() - ORIGIN_Y + TEXT_HEIGHT;
    }

    /**
     * Draws the machine at work.
     *
     * @param graphics graphics to draw with
     * @param run what the machine makes and of what
     * @param time how long the run really takes
     */
    void draw(GuiGraphics graphics, MachineRun run, Component time) {
        int progress = (int) Math.floorMod(Util.getMillis() / TICK_MILLIS, (long) RUN_TICKS);
        MachineRun now = run.at(progress, RUN_TICKS);
        if (smelts) {
            now = progress < MELTING_TICKS ? run.at(progress, MELTING_TICKS)
                    : run.cooling(progress - MELTING_TICKS, RUN_TICKS - MELTING_TICKS);
        }
        background.draw(graphics);
        if (smelts) {
            graphics.fill(SWITCH_X, SWITCH_Y, WIDTH, SWITCH_Y + SWITCH_HEIGHT, PANEL);
        }
        MachineWindow.draw(graphics, -ORIGIN_X, -ORIGIN_Y, picture, now, FLAME);
        graphics.drawString(Minecraft.getInstance().font, time, layout.pictureX() - ORIGIN_X,
                layout.bottom() - ORIGIN_Y + 1, TEXT_COLOR, false);
    }
}
