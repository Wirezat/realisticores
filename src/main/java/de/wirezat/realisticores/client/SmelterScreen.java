package de.wirezat.realisticores.client;

import de.wirezat.realisticores.client.machine.MachineWindow;
import de.wirezat.realisticores.client.machine.MoltenSlot;
import de.wirezat.realisticores.smelter.SmelterMenu;
import java.util.function.BooleanSupplier;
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
    protected void init() {
        super.init();
        if (menu.station().hasSwitch()) {
            addSwitch("mix", SmelterMenu.MIX, () -> !menu.smelts());
            addSwitch("smelt", SmelterMenu.SMELT, menu::smelts);
        }
    }

    /**
     * Adds one of the two buttons of the switch.
     *
     * @param mode name of the mode
     * @param button number of the button in the menu and its place from the left
     * @param chosen tells whether the mode is on
     */
    private void addSwitch(String mode, int button, BooleanSupplier chosen) {
        addRenderableWidget(new ModeButton(leftPos + SmelterMenu.SWITCH_X + button * SmelterMenu.SWITCH_STEP,
                topPos + SmelterMenu.SWITCH_Y, menu.station().getSerializedName(), mode, chosen,
                () -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, button)));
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
