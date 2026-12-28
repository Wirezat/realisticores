package de.wirezat.realisticores.client;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.smelter.SmelterMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Screen of the crucible and the shaft furnace: the ore melts down in a pot above the fire. */
public class SmelterScreen extends AbstractContainerScreen<SmelterMenu> {
    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "textures/gui/container/smelter.png");
    private static final int FLAME_SIZE = 14;
    private static final int ARROW_WIDTH = 22;
    private static final int POT_WIDTH = 30;
    private static final int POT_STAGES = 8;

    /**
     * Creates the screen.
     *
     * @param menu the smelter menu
     * @param inventory player inventory
     * @param title title shown above the slots
     */
    public SmelterScreen(SmelterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.isLit()) {
            int flame = menu.litProgress(FLAME_SIZE);
            graphics.blit(TEXTURE, leftPos + 44, topPos + 36 + FLAME_SIZE - flame, 176, FLAME_SIZE - flame,
                    FLAME_SIZE, flame);
            graphics.blit(TEXTURE, leftPos + 77, topPos + 60, 176, 29, POT_WIDTH, 8);
        }
        graphics.blit(TEXTURE, leftPos + 114, topPos + 21, 176, 14, menu.progress(ARROW_WIDTH), 15);
        if (menu.isSmelting()) {
            int stage = Math.min(POT_STAGES - 1, menu.progress(POT_STAGES));
            graphics.blit(TEXTURE, leftPos + 77, topPos + 31, stage * POT_WIDTH, 168, POT_WIDTH, 32);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }
}
