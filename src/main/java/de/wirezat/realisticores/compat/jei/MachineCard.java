package de.wirezat.realisticores.compat.jei;

import de.wirezat.realisticores.client.machine.MachinePicture;
import de.wirezat.realisticores.client.machine.MachineWindow;
import de.wirezat.realisticores.machine.MachineRun;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The part of a machine window that JEI shows, always in the middle of a run of 10 seconds. */
final class MachineCard {
    static final int ORIGIN_X = 7;
    static final int ORIGIN_Y = 14;
    static final int WIDTH = 162;
    static final int HEIGHT = 76;
    private static final int WINDOW_HEIGHT = 66;
    private static final int RUN_TICKS = 200;
    private static final int TICK_MILLIS = 50;
    private static final int FLAME = 14;
    private static final int TEXT_COLOR = 0xFF404040;

    private final IDrawable background;
    private final MachinePicture picture;

    /**
     * Creates the card.
     *
     * @param helper JEI drawing helper
     * @param machine block id of the machine
     */
    MachineCard(IGuiHelper helper, String machine) {
        background = helper.createDrawable(MachineWindow.sheet(machine), ORIGIN_X, ORIGIN_Y, WIDTH, WINDOW_HEIGHT);
        picture = new MachinePicture(machine, "jei");
    }

    /**
     * Draws the machine at work.
     *
     * @param graphics graphics to draw with
     * @param tint item whose colour the glow has
     * @param byproduct second result, air without one
     * @param crystals number of crystals the run yields, 0 in a smelter
     * @param time how long the run really takes
     */
    void draw(GuiGraphics graphics, Item tint, Item byproduct, int crystals, Component time) {
        int progress = (int) Math.floorMod(Util.getMillis() / TICK_MILLIS, (long) RUN_TICKS);
        background.draw(graphics);
        MachineWindow.draw(graphics, -ORIGIN_X, -ORIGIN_Y, picture, new MachineRun(MachineRun.State.RUNNING, progress,
                RUN_TICKS, tint, byproduct, Items.AIR, crystals), FLAME);
        graphics.drawString(Minecraft.getInstance().font, time, MachineWindow.PICTURE_X - ORIGIN_X, WINDOW_HEIGHT + 1,
                TEXT_COLOR, false);
    }
}
