package de.wirezat.realisticores.client.book;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** One frame of the book: draws and remembers what lies under the mouse. */
final class BookCanvas {
    static final int TEXT_WIDTH = 114;
    static final int LINE = 9;
    static final int SLOT = 18;
    static final int INK = 0x2B2116;
    static final int SOFT = 0x8A7A5C;
    static final int GREEN = 0x2E6B2E;
    static final int PAPER = 0xFBF2DA;
    static final int HOVER = 0xEAD9B2;
    static final int WHITE = 0xFFFFFF;
    static final int LINK_HOVER = 0x7A3A10;

    private static final int ICON = 16;
    private static final int ABOVE_ITEMS = 200;
    private static final int TITLE_EXTRA = 5;
    private static final int[] DIAMOND = {1, 3, 5, 3, 1};

    final GuiGraphics graphics;
    final Font font;
    private final int mouseX;
    private final int mouseY;
    private final List<Hit> hits = new ArrayList<>();

    /**
     * An area that reacts to the mouse.
     *
     * @param x left edge in pixels
     * @param y top edge in pixels
     * @param width width in pixels
     * @param height height in pixels
     * @param tip lines of the tooltip, empty for none
     * @param click what a click does, null for nothing
     * @param low whether any other area under the mouse wins
     */
    record Hit(int x, int y, int width, int height, List<Component> tip, @Nullable Runnable click, boolean low) {
        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + height;
        }
    }

    /**
     * Creates the canvas of a frame.
     *
     * @param graphics graphics to draw with
     * @param font the font
     * @param mouseX X of the mouse in pixels
     * @param mouseY Y of the mouse in pixels
     */
    BookCanvas(GuiGraphics graphics, Font font, int mouseX, int mouseY) {
        this.graphics = graphics;
        this.font = font;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
    }

    /**
     * Turns a text into a grey tooltip line.
     *
     * @param text the text
     * @return the line
     */
    static Component soft(Component text) {
        return text.copy().withStyle(ChatFormatting.GRAY);
    }

    /**
     * Fills a rectangle.
     *
     * @param x left edge in pixels
     * @param y top edge in pixels
     * @param width width in pixels
     * @param height height in pixels
     * @param color opaque colour as RGB
     */
    void rect(int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + height, 0xFF000000 | color);
    }

    /**
     * Covers an item with a translucent colour.
     *
     * @param x left edge of the item in pixels
     * @param y top edge of the item in pixels
     * @param color colour as ARGB
     */
    void veil(int x, int y, int color) {
        graphics.fill(RenderType.guiOverlay(), x, y, x + ICON, y + ICON, ABOVE_ITEMS, color);
    }

    /**
     * Draws text without a shadow.
     *
     * @param text the text
     * @param x left edge in pixels
     * @param y top edge in pixels
     * @param color colour as RGB
     */
    void text(Component text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color, false);
    }

    /**
     * Draws text centred on a side.
     *
     * @param text the text
     * @param x left edge of the side in pixels
     * @param y top edge in pixels
     * @param color colour as RGB
     */
    void centered(Component text, int x, int y, int color) {
        text(text, x + (TEXT_WIDTH - font.width(text)) / 2, y, color);
    }

    /**
     * Draws a white number above an item.
     *
     * @param number the number
     * @param right right edge in pixels
     * @param y top edge in pixels
     */
    void badge(int number, int right, int y) {
        String text = String.valueOf(number);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, ABOVE_ITEMS);
        graphics.drawString(font, text, right - font.width(text), y, WHITE, true);
        graphics.pose().popPose();
    }

    /**
     * Forgets every area, for a window that covers them.
     */
    void coverHits() {
        hits.clear();
    }

    /**
     * Adds an area that reacts to the mouse.
     *
     * @param hit the area
     * @return true if the mouse is over it
     */
    boolean add(Hit hit) {
        hits.add(hit);
        return hit.contains(mouseX, mouseY);
    }

    /**
     * Adds an area that reacts to the mouse.
     *
     * @param x left edge in pixels
     * @param y top edge in pixels
     * @param width width in pixels
     * @param height height in pixels
     * @param tip lines of the tooltip, empty for none
     * @param click what a click does, null for nothing
     * @return true if the mouse is over it
     */
    boolean hit(int x, int y, int width, int height, List<Component> tip, @Nullable Runnable click) {
        return add(new Hit(x, y, width, height, tip, click, false));
    }

    /**
     * Finds the area at a position.
     *
     * @param x X in pixels
     * @param y Y in pixels
     * @return the topmost area, one that gives way only if there is no other
     */
    Optional<Hit> at(double x, double y) {
        List<Hit> under = hits.stream().filter(hit -> hit.contains(x, y)).toList();
        return under.stream().filter(hit -> !hit.low()).reduce((first, last) -> last)
                .or(() -> under.stream().reduce((first, last) -> last));
    }

    /** Draws the tooltip of the area under the mouse. */
    void tooltip() {
        at(mouseX, mouseY).map(Hit::tip).filter(tip -> !tip.isEmpty())
                .ifPresent(tip -> graphics.renderComponentTooltip(font, tip, mouseX, mouseY));
    }

    /**
     * Breaks a heading into lines.
     *
     * @param title the heading
     * @return its lines
     */
    private List<Component> titleLines(Component title) {
        return BookLayout.wrap(List.of(new Run(title.getString(), false, Optional.empty())), TEXT_WIDTH, font::width)
                .stream().map(line -> line.stream().map(Run::text).reduce("", String::concat).stripTrailing())
                .<Component>map(Component::literal).toList();
    }

    /**
     * Gives the height of a heading with its ornament.
     *
     * @param title the heading
     * @param font the font
     * @return height in pixels
     */
    static int titleHeight(Component title, Font font) {
        return BookLayout.wrap(List.of(new Run(title.getString(), false, Optional.empty())), TEXT_WIDTH, font::width)
                .size() * LINE + TITLE_EXTRA;
    }

    /**
     * Draws a centred heading with an ornament below.
     *
     * @param title the heading
     * @param x left edge of the side in pixels
     * @param y top edge in pixels
     * @return Y below the ornament
     */
    int head(Component title, int x, int y) {
        int below = y;
        for (Component line : titleLines(title)) {
            centered(line, x, below, 0x000000);
            below += LINE;
        }
        int middle = x + TEXT_WIDTH / 2;
        rect(middle - 44, below + 1, 34, 1, 0xB98A3C);
        rect(middle + 10, below + 1, 34, 1, 0xB98A3C);
        rect(middle - 7, below, 1, 3, 0xB98A3C);
        rect(middle + 6, below, 1, 3, 0xB98A3C);
        for (int i = 0; i < DIAMOND.length; i++) {
            rect(middle - DIAMOND[i] / 2, below - 1 + i, DIAMOND[i], 1, i < 2 ? 0xE6B85A : 0x8A5A18);
        }
        return below + TITLE_EXTRA;
    }

    /**
     * Draws a slot with an item on the paper.
     *
     * @param stack the item
     * @param x left edge in pixels
     * @param y top edge in pixels
     * @param known false to show the item faded
     * @param tip lines of the tooltip
     * @param click what a click does, null for nothing
     */
    void slot(ItemStack stack, int x, int y, boolean known, List<Component> tip, @Nullable Runnable click) {
        rect(x, y, SLOT, SLOT, 0xD8C69C);
        rect(x + 1, y + 1, SLOT - 1, SLOT - 1, 0xFFFAEE);
        rect(x + 1, y + 1, ICON, ICON, HOVER);
        graphics.renderFakeItem(stack, x + 1, y + 1);
        graphics.renderItemDecorations(font, stack, x + 1, y + 1);
        if (!known) {
            veil(x + 1, y + 1, 0xC0EAD9B2);
        }
        if (hit(x, y, SLOT, SLOT, tip, click)) {
            veil(x + 1, y + 1, 0x80FFFFFF);
        }
    }

    /**
     * Draws an underlined line that can be clicked, cut to the width of the side.
     *
     * @param text the text
     * @param x left edge in pixels
     * @param y top edge in pixels
     * @param click what a click does
     */
    void link(Component text, int x, int y, Runnable click) {
        String full = text.getString();
        boolean fits = font.width(full) <= TEXT_WIDTH;
        String shown = fits ? full : font.plainSubstrByWidth(full, TEXT_WIDTH - font.width("...")) + "...";
        int width = font.width(shown);
        boolean over = hit(x, y - 1, width, LINE + 1, fits ? List.of() : List.of(text), click);
        text(Component.literal(shown), x, y, over ? LINK_HOVER : 0x000000);
        rect(x, y + 8, width - 1, 1, over ? LINK_HOVER : 0xB09A70);
    }

    /**
     * Draws a filled circle.
     *
     * @param centerX X of the middle in pixels
     * @param centerY Y of the middle in pixels
     * @param radius radius in pixels
     * @param color colour as RGB
     */
    void disc(int centerX, int centerY, int radius, int color) {
        for (int row = -radius; row <= radius; row++) {
            int half = (int) Math.sqrt((radius + 0.4) * (radius + 0.4) - row * row);
            rect(centerX - half, centerY + row, 2 * half + 1, 1, color);
        }
    }
}
