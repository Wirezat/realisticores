package de.wirezat.realisticores.client;

import de.wirezat.realisticores.client.machine.MachineWindow;
import de.wirezat.realisticores.smelter.SmelterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/** Window of the smelters. */
public class SmelterScreen extends MachineWindow<SmelterMenu> {
    /**
     * Creates the screen.
     *
     * @param menu the smelter menu
     * @param inventory player inventory
     * @param title title shown above the slots
     */
    public SmelterScreen(SmelterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, menu.station().getSerializedName());
    }

    @Override
    protected void renderSlot(GuiGraphics graphics, Slot slot) {
        if (!(slot instanceof SmelterMenu.StarSlot)) {
            super.renderSlot(graphics, slot);
        }
    }
}
