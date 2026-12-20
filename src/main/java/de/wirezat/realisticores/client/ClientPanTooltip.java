package de.wirezat.realisticores.client;

import de.wirezat.realisticores.indicator.PanTooltip;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipComponent;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.resources.language.I18n;
import org.joml.Matrix4f;

/** Draws the water of a pan as a text and a bar across the tooltip. */
public final class ClientPanTooltip implements ClientTooltipComponent {
    private static final String WATER_KEY = "tooltip.realisticores.pan.water";
    private static final int BAR_TOP = 10;
    private static final int BAR_HEIGHT = 7;
    private static final int BOTTOM_GAP = 2;
    private static final int MIN_WIDTH = 60;
    private static final int STROKE_SPACING = 2;
    private static final int WATER_COLOR = 0xFF3264FF;
    private static final int EMPTY_COLOR = 0xFF6B6B6B;

    private final int water;
    private final int textWidth;

    /**
     * Prepares a pan tooltip.
     *
     * @param tooltip the pan's state
     */
    public ClientPanTooltip(PanTooltip tooltip) {
        this.water = tooltip.water();
        this.textWidth = tooltip.textWidth();
    }

    @Override
    public int getHeight() {
        return BAR_TOP + BAR_HEIGHT + BOTTOM_GAP;
    }

    @Override
    public int getWidth(Font font) {
        return Math.max(textWidth, MIN_WIDTH);
    }

    @Override
    public void renderText(Font font, int x, int y, Matrix4f matrix, MultiBufferSource.BufferSource buffers) {
        font.drawInBatch(I18n.get(WATER_KEY, water), x, y, WATER_COLOR, true, matrix, buffers,
                Font.DisplayMode.NORMAL, 0, LightTexture.FULL_BRIGHT);
    }

    @Override
    public void renderImage(Font font, int x, int y, GuiGraphics graphics) {
        int strokes = getWidth(font) / STROKE_SPACING;
        for (int i = 0; i < strokes; i++) {
            int left = x + i * STROKE_SPACING;
            graphics.fill(left, y + BAR_TOP, left + 1, y + BAR_TOP + BAR_HEIGHT,
                    i * 100 < water * strokes ? WATER_COLOR : EMPTY_COLOR);
        }
    }
}
