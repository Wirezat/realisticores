package de.wirezat.realisticores.client;

import de.wirezat.realisticores.client.machine.MachineWindow;
import de.wirezat.realisticores.press.CrystalPressMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;

/** Window of the crystal press with a gauge for the seed crystal at work. */
public class CrystalPressScreen extends MachineWindow<CrystalPressMenu> {
    private static final int GAUGE_X = 31;
    private static final int GAUGE_BOTTOM = 74;
    private static final int GAUGE_WIDTH = 2;
    private static final int GAUGE_HEIGHT = 16;
    private static final int GAUGE_COLOR = 0xFF373737;

    /**
     * Creates the screen.
     *
     * @param menu the press menu
     * @param inventory player inventory
     * @param title title shown above the slots
     */
    public CrystalPressScreen(CrystalPressMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, "crystal_press");
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        int left = leftPos + GAUGE_X;
        int bottom = topPos + GAUGE_BOTTOM;
        graphics.fill(left, bottom - GAUGE_HEIGHT, left + GAUGE_WIDTH, bottom, GAUGE_COLOR);
        graphics.fill(left, bottom - menu.seedProgress(GAUGE_HEIGHT), left + GAUGE_WIDTH, bottom, DIAMOND);
    }
}
