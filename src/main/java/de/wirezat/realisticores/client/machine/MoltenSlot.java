package de.wirezat.realisticores.client.machine;

import de.wirezat.realisticores.client.MoltenLook;
import de.wirezat.realisticores.machine.MeltColor;
import de.wirezat.realisticores.smelter.SmelterMenu;
import de.wirezat.realisticores.smelter.Station;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FastColor;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions;

/** Molten metal in a slot of a furnace window, which turns matt as it cools down. */
public final class MoltenSlot {
    private static final int SIZE = 16;
    private static final int CAPACITY = 360;
    private static final int TICKS = 20;
    private static final int EMPTY = 0xFF8B8B8B;
    private static final int CRUST = 0x967869;
    private static final int BAR_X = 12;
    private static final int BAR_WIDTH = 4;
    private static final int BAR_HEIGHT = 14;
    private static final int SOOT = 0xFF1F171A;
    private static final int DARK_SOOT = 0xFF140F12;

    private MoltenSlot() {
    }

    /**
     * Gives how high the metal stands.
     *
     * @param amount amount in mB
     * @return height in pixels, at least 1 and at most 16
     */
    static int height(int amount) {
        return Math.clamp(Math.round((float) SIZE * amount / CAPACITY), 1, SIZE);
    }

    /**
     * Gives how far the bar for the cooling is filled.
     *
     * @param left ticks until the metal is solid
     * @param total ticks the whole cooling takes
     * @return filled height in pixels, 14 to 0
     */
    static int barHeight(int left, int total) {
        return Math.ceilDiv(BAR_HEIGHT * left, total);
    }

    /**
     * Gives the colour of cooling metal.
     *
     * @param melt colour of the hot metal as 0xRRGGBB
     * @param cooled share of the cooling that has passed, 0 to 1
     * @return the colour as 0xRRGGBB
     */
    static int matt(int melt, float cooled) {
        int cold = MachineRenderer.mix(MachineRenderer.mix(melt, CRUST, 0.45F), 0, 0.2F);
        return MachineRenderer.mix(melt, cold, cooled);
    }

    /**
     * Gives what is in a place, while a run melts only what has already run out of the furnace.
     *
     * @param menu menu of the furnace
     * @param place the place
     * @return metal, amount and cooling
     */
    public static SmelterMenu.Molten shown(SmelterMenu menu, SmelterMenu.MoltenPlace place) {
        SmelterMenu.Molten metal = menu.molten(place);
        if (place == SmelterMenu.MoltenPlace.INPUT || menu.progress() == 0) {
            return metal;
        }
        float arrived = Tap.of(menu.station()).arrived(place, (float) menu.progress() / menu.total());
        int amount = Math.round(metal.stack().getAmount() * arrived);
        return new SmelterMenu.Molten(metal.stack().copyWithAmount(amount), metal.left(), metal.total());
    }

    /**
     * Draws the metal and, while it cools down, a sinking bar.
     *
     * @param graphics graphics to draw with
     * @param x left edge of the slot
     * @param y top edge of the slot
     * @param metal what is in the slot
     * @param station furnace whose material frames the bar
     */
    public static void draw(GuiGraphics graphics, int x, int y, SmelterMenu.Molten metal, Station station) {
        if (metal.stack().isEmpty()) {
            return;
        }
        Fluid fluid = metal.stack().getFluid();
        IClientFluidTypeExtensions look = IClientFluidTypeExtensions.of(fluid);
        int melt = look.getTintColor(metal.stack()) & MachineRenderer.WHITE;
        int color = matt(melt, metal.cooled());
        TextureAtlasSprite sprite = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS)
                .apply(MoltenLook.still(metal.stack()));
        int height = height(metal.stack().getAmount());
        graphics.fill(x, y, x + SIZE, y + SIZE, EMPTY);
        graphics.enableScissor(x, y + SIZE - height, x + SIZE, y + SIZE);
        graphics.blit(x, y, 0, SIZE, SIZE, sprite, FastColor.ARGB32.red(color) / 255F,
                FastColor.ARGB32.green(color) / 255F, FastColor.ARGB32.blue(color) / 255F, 1);
        graphics.disableScissor();
        if (metal.isCooling()) {
            bar(graphics, x + BAR_X, y, barHeight(metal.left(), metal.total()), new MeltColor(melt, 0), station);
        }
    }

    /**
     * Draws the bar as a small copy of the progress bar.
     *
     * @param graphics graphics to draw with
     * @param x left edge
     * @param y top edge
     * @param height filled height in pixels
     * @param melt colours of the hot metal
     * @param station furnace whose material frames the bar
     */
    private static void bar(GuiGraphics graphics, int x, int y, int height, MeltColor melt, Station station) {
        int light = switch (station) {
            case CRUCIBLE -> 0xFFD0AE8A;
            case SHAFT_FURNACE -> 0xFFC9B092;
            case PHLEGETHON_FORGE -> 0xFF862228;
        };
        int dark = switch (station) {
            case CRUCIBLE -> 0xFF6D4C40;
            case SHAFT_FURNACE -> 0xFF644D3A;
            case PHLEGETHON_FORGE -> 0xFF450C16;
        };
        int clock = MachinePicture.clock();
        graphics.drawManaged(() -> {
            graphics.fill(x, y, x + BAR_WIDTH, y + SIZE, light);
            graphics.fill(x + 1, y + 1, x + BAR_WIDTH, y + SIZE, dark);
            graphics.fill(x + 1, y + 1, x + 2, y + SIZE - 1, DARK_SOOT);
            graphics.fill(x + 2, y + 1, x + 3, y + SIZE - 1, SOOT);
            for (int i = 1; i <= height; i++) {
                int row = SIZE - 1 - i;
                boolean shine = i == height || (row + clock) % SIZE < 2;
                int left = shine ? melt.hot() : MachineRenderer.mix(melt.melt(), melt.hot(), 0.5F);
                int right = shine ? melt.hot() : melt.melt();
                graphics.fill(x + 1, y + row, x + 2, y + row + 1, 0xFF000000 | left);
                graphics.fill(x + 2, y + row, x + 3, y + row + 1, 0xFF000000 | right);
            }
        });
    }

    /**
     * Names the metal, its amount and the time until it is solid.
     *
     * @param metal what is in the slot, not empty
     * @return the lines
     */
    public static List<Component> tooltip(SmelterMenu.Molten metal) {
        List<Component> lines = new ArrayList<>();
        lines.add(metal.stack().getHoverName());
        lines.add(Component.translatable("gui.realisticores.smelter.amount", metal.stack().getAmount()));
        if (metal.isCooling()) {
            lines.add(Component.translatable("gui.realisticores.smelter.cooling",
                    Math.ceilDiv(metal.left(), TICKS)));
        }
        return lines;
    }
}
