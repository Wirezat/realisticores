package de.wirezat.realisticores.client;

import de.wirezat.realisticores.RealisticOres;
import java.util.function.BooleanSupplier;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

/** One of the two buttons that set whether a furnace mixes or melts ingots, pushed in while its mode is on. */
class ModeButton extends AbstractButton {
    static final int SIZE = 18;

    private final String sprite;
    private final BooleanSupplier chosen;
    private final Runnable choose;

    /**
     * Creates the button.
     *
     * @param x left edge on the screen
     * @param y top edge on the screen
     * @param machine block id of the furnace
     * @param mode mix or smelt
     * @param chosen tells whether the mode is on
     * @param choose turns the mode on
     */
    ModeButton(int x, int y, String machine, String mode, BooleanSupplier chosen, Runnable choose) {
        super(x, y, SIZE, SIZE, Component.translatable("gui.realisticores.smelter." + mode));
        sprite = "container/smelter/" + machine + "_" + mode;
        this.chosen = chosen;
        this.choose = choose;
        setTooltip(Tooltip.create(getMessage()));
    }

    @Override
    public void onPress() {
        choose.run();
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.blitSprite(ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID,
                sprite + (chosen.getAsBoolean() ? "_on" : "_off")), getX(), getY(), SIZE, SIZE);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput output) {
        defaultButtonNarrationText(output);
    }
}
