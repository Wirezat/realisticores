package de.wirezat.realisticores.client;

import de.wirezat.realisticores.client.machine.MachineWindow;
import de.wirezat.realisticores.client.machine.MoltenSlot;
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
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        super.renderBg(graphics, partialTick, mouseX, mouseY);
        for (SmelterMenu.MoltenPlace place : SmelterMenu.MoltenPlace.values()) {
            MoltenSlot.draw(graphics, leftPos + place.x(), topPos + place.y(), MoltenSlot.shown(menu, place),
                    menu.station());
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        for (SmelterMenu.MoltenPlace place : SmelterMenu.MoltenPlace.values()) {
            SmelterMenu.Molten metal = MoltenSlot.shown(menu, place);
            if (!metal.stack().isEmpty() && isHovering(place.x(), place.y(), 16, 16, mouseX, mouseY)) {
                graphics.renderComponentTooltip(font, MoltenSlot.tooltip(metal), mouseX, mouseY);
            }
        }
    }

    @Override
    protected void renderSlot(GuiGraphics graphics, Slot slot) {
        if (!(slot instanceof SmelterMenu.StarSlot)) {
            super.renderSlot(graphics, slot);
        }
    }
}
