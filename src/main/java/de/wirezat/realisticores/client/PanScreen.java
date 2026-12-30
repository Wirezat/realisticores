package de.wirezat.realisticores.client;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.indicator.Grains;
import de.wirezat.realisticores.indicator.IndicatorLook;
import de.wirezat.realisticores.indicator.Indicators;
import de.wirezat.realisticores.indicator.ModPan;
import de.wirezat.realisticores.indicator.PanItem;
import de.wirezat.realisticores.ore.Indicator;
import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Lists every indicator mineral of the pan in a hand: grams of the last wash and grams collected in the pan. */
public final class PanScreen extends Screen {
    private static final List<Indicator> MINERALS = Indicators.all();
    private static final String GRAMS_KEY = "tooltip.realisticores.pan.grams";
    private static final String WATER_KEY = "tooltip.realisticores.pan.water";
    private static final ResourceLocation LAST_SYMBOL = sprite("measurement");
    private static final ResourceLocation CONTENT_SYMBOL = sprite("content");
    private static final Component MINERAL = Component.translatable("screen.realisticores.pan.mineral");
    private static final Component LAST = Component.translatable("screen.realisticores.pan.last");
    private static final Component CONTENT = Component.translatable("screen.realisticores.pan.content");
    private static final Component NONE = Component.translatable("screen.realisticores.pan.none");
    private static final int ICON_SIZE = 16;
    private static final int SYMBOL_SIZE = 9;
    private static final int ROW_HEIGHT = 18;
    private static final int PADDING = 8;
    private static final int GAP = 12;
    private static final int TITLE_HEIGHT = 14;
    private static final int MARGIN = 16;
    private static final int TEXT_OFFSET = 4;
    private static final int SLOT_SIZE = 18;
    private static final int PANEL_COLOR = 0xFFC6C6C6;
    private static final int OUTLINE_COLOR = 0xFF000000;
    private static final int LIGHT_COLOR = 0xFFFFFFFF;
    private static final int SHADE_COLOR = 0xFF555555;
    private static final int SLOT_SHADE_COLOR = 0xFF373737;
    private static final int SLOT_COLOR = 0xFF8B8B8B;
    private static final int TEXT_COLOR = 0xFF404040;
    private static final int ZERO_COLOR = 0xFF8B8B8B;
    private static final int WATER_COLOR = 0xFF1E4BC8;
    private static final String WIDEST_GRAMS = "000.0";

    private final InteractionHand hand;
    private int nameWidth;
    private int numberWidth;
    private int panelWidth;
    private int panelHeight;
    private int visibleRows;
    private int scroll;

    /**
     * Creates the screen for the pan in a hand.
     *
     * @param title name of the pan
     * @param hand the hand holding the pan
     */
    private PanScreen(Component title, InteractionHand hand) {
        super(title);
        this.hand = hand;
    }

    /**
     * Writes grams in the language of the game.
     *
     * @param tenths tenths of a gram
     * @return the amount with its unit
     */
    public static Component grams(int tenths) {
        NumberFormat format = NumberFormat.getNumberInstance(Locale.forLanguageTag(
                Minecraft.getInstance().getLanguageManager().getSelected().replace('_', '-')));
        format.setMinimumFractionDigits(1);
        format.setMaximumFractionDigits(1);
        return Component.literal(I18n.get(GRAMS_KEY, format.format(tenths / 10.0)));
    }

    /**
     * Opens the screen for the pan in a hand of the local player.
     *
     * @param pan the pan
     * @param hand the hand holding it
     */
    public static void open(ItemStack pan, InteractionHand hand) {
        Minecraft.getInstance().setScreen(new PanScreen(pan.getHoverName(), hand));
    }

    /**
     * Names a sprite of the pan.
     *
     * @param name sprite name
     * @return sprite id in the GUI atlas
     */
    public static ResourceLocation sprite(String name) {
        return ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "pan/" + name);
    }

    /**
     * Gives the pan the screen shows.
     *
     * @return the pan in the hand, empty if the hand no longer holds one
     */
    private ItemStack pan() {
        ItemStack stack = minecraft == null || minecraft.player == null ? ItemStack.EMPTY
                : minecraft.player.getItemInHand(hand);
        return stack.getItem() instanceof PanItem ? stack : ItemStack.EMPTY;
    }

    @Override
    protected void init() {
        nameWidth = MINERALS.stream().mapToInt(mineral -> font.width(Indicators.item(mineral).getDescription()))
                .max().orElse(0);
        numberWidth = Math.max(font.width(I18n.get(GRAMS_KEY, WIDEST_GRAMS)),
                SYMBOL_SIZE + TEXT_OFFSET + Math.max(font.width(LAST), font.width(CONTENT)));
        panelWidth = 2 * PADDING + SLOT_SIZE + TEXT_OFFSET + nameWidth + 2 * (GAP + numberWidth);
        visibleRows = Mth.clamp((height - 2 * MARGIN - 2 * PADDING - 2 * TITLE_HEIGHT) / ROW_HEIGHT, 1,
                MINERALS.size());
        panelHeight = 2 * PADDING + 2 * TITLE_HEIGHT + visibleRows * ROW_HEIGHT;
        scroll = Mth.clamp(scroll, 0, MINERALS.size() - visibleRows);
    }

    @Override
    public void tick() {
        if (pan().isEmpty()) {
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, MINERALS.size() - visibleRows);
        return true;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        ItemStack pan = pan();
        int left = (width - panelWidth) / 2;
        int top = (height - panelHeight) / 2;
        drawPanel(graphics, left, top, left + panelWidth, top + panelHeight);
        int x = left + PADDING;
        int y = top + PADDING;
        int right = left + panelWidth - PADDING;
        graphics.drawString(font, title, x, y, TEXT_COLOR, false);
        String water = I18n.get(WATER_KEY, PanItem.water(pan) * 100 / PanItem.CAPACITY);
        graphics.drawString(font, water, right - font.width(water), y, WATER_COLOR, false);
        y += TITLE_HEIGHT;
        int lastRight = right - GAP - numberWidth;
        graphics.drawString(font, MINERAL, x, y, TEXT_COLOR, false);
        drawHeader(graphics, LAST_SYMBOL, LAST, lastRight, y);
        drawHeader(graphics, CONTENT_SYMBOL, CONTENT, right, y);
        y += TITLE_HEIGHT;
        @Nullable Grains last = pan.get(ModPan.LAST);
        @Nullable IndicatorLook look = pan.get(ModPan.LOOK);
        Grains content = pan.getOrDefault(ModPan.CONTENT, Grains.NONE);
        for (int row = 0; row < visibleRows; row++) {
            Indicator mineral = MINERALS.get(scroll + row);
            drawSlot(graphics, x, y);
            if (look != null && mineral.id().equals(look.indicator())) {
                graphics.blitSprite(sprite(look.sprite()), x + 1, y + 1, ICON_SIZE, ICON_SIZE);
            } else {
                graphics.renderFakeItem(new ItemStack(Indicators.item(mineral)), x + 1, y + 1);
            }
            int textY = y + TEXT_OFFSET + 1;
            graphics.drawString(font, Indicators.item(mineral).getDescription(), x + SLOT_SIZE + TEXT_OFFSET, textY,
                    TEXT_COLOR, false);
            drawGrams(graphics, last == null ? -1 : last.get(mineral.id()), lastRight, textY);
            drawGrams(graphics, content.get(mineral.id()), right, textY);
            y += ROW_HEIGHT;
        }
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
    }

    /**
     * Draws a panel like the inventory: grey face, black outline with cut corners, light top left and dark bottom
     * right edges.
     *
     * @param graphics graphics to draw with
     * @param left left edge in pixels
     * @param top top edge in pixels
     * @param right right edge in pixels, exclusive
     * @param bottom bottom edge in pixels, exclusive
     */
    private static void drawPanel(GuiGraphics graphics, int left, int top, int right, int bottom) {
        graphics.fill(left + 1, top, right - 1, bottom, OUTLINE_COLOR);
        graphics.fill(left, top + 1, right, bottom - 1, OUTLINE_COLOR);
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1, LIGHT_COLOR);
        graphics.fill(left + 3, top + 3, right - 1, bottom - 1, SHADE_COLOR);
        graphics.fill(left + 3, top + 3, right - 3, bottom - 3, PANEL_COLOR);
    }

    /**
     * Draws an empty inventory slot.
     *
     * @param graphics graphics to draw with
     * @param x left edge in pixels
     * @param y top edge in pixels
     */
    private static void drawSlot(GuiGraphics graphics, int x, int y) {
        graphics.fill(x, y, x + SLOT_SIZE, y + SLOT_SIZE, SLOT_SHADE_COLOR);
        graphics.fill(x + 1, y + 1, x + SLOT_SIZE, y + SLOT_SIZE, LIGHT_COLOR);
        graphics.fill(x + 1, y + 1, x + SLOT_SIZE - 1, y + SLOT_SIZE - 1, SLOT_COLOR);
    }

    /**
     * Draws a column header right-aligned with its symbol in front.
     *
     * @param graphics graphics to draw with
     * @param symbol symbol in front of the text
     * @param text header text
     * @param right right edge in pixels
     * @param y top edge in pixels
     */
    private void drawHeader(GuiGraphics graphics, ResourceLocation symbol, Component text, int right, int y) {
        int textLeft = right - font.width(text);
        graphics.blitSprite(symbol, textLeft - TEXT_OFFSET - SYMBOL_SIZE, y - 1, SYMBOL_SIZE, SYMBOL_SIZE);
        graphics.drawString(font, text, textLeft, y, TEXT_COLOR, false);
    }

    /**
     * Draws grams right-aligned, grey for none and a dash if unknown.
     *
     * @param graphics graphics to draw with
     * @param tenths tenths of a gram, negative if unknown
     * @param right right edge in pixels
     * @param y top edge in pixels
     */
    private void drawGrams(GuiGraphics graphics, int tenths, int right, int y) {
        Component text = tenths < 0 ? NONE : grams(tenths);
        graphics.drawString(font, text, right - font.width(text), y, tenths > 0 ? TEXT_COLOR : ZERO_COLOR, false);
    }
}
