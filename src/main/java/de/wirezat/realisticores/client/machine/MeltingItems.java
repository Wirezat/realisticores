package de.wirezat.realisticores.client.machine;

import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.machine.MeltColor;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

/** The four real items that jump into a crucible or a shaft furnace, glow and melt there. */
enum MeltingItems {
    CRUCIBLE(94, 12, 0, new float[][] {{-4.5F, 22}, {4.5F, 22}, {-4.5F, 16}, {4, 15}}, 0.16F, 0.42F, 0.24F, 0.26F,
            0.03F),
    SHAFT_FURNACE(91.5F, 14, 30, new float[][] {{-8, 8}, {8, 8}, {-1, 7}, {3, 8}}, 0.14F, 0.5F, 0.36F, 0.2F, 0.05F);

    static final int COUNT = 4;
    private static final int SECOND = 2;
    private static final float[][] SLOTS = {{18, 26}, {18, 49}};
    private static final float[] ARCS = {30, 70};
    private static final float MOUTH = 0.72F;
    private static final float HOTTEST = 0.72F;
    private static final int ICON = 16;
    private static final int HEIGHT = 90;
    private static final int COVER_HEIGHT = 110;
    private static final float COVER = 0.6F;

    private final float middle;
    private final float mouth;
    private final float sinking;
    private final float[][] places;
    private final float warmFrom;
    private final float warmTo;
    private final float meltFrom;
    private final float melting;
    private final float gap;

    /**
     * Creates the items of a machine.
     *
     * @param middle column of the middle of the opening in the window
     * @param mouth row in the window the items fall from
     * @param sinking pixels the charge sinks during a run
     * @param places where the items rest: distance from the middle and row in the picture
     * @param warmFrom point in the run at which the items start to glow
     * @param warmTo point at which they glow brightest
     * @param meltFrom point at which the first item starts to melt
     * @param melting share of the run an item takes to melt
     * @param gap share of the run between two items
     */
    MeltingItems(float middle, float mouth, float sinking, float[][] places, float warmFrom, float warmTo,
            float meltFrom, float melting, float gap) {
        this.middle = middle;
        this.mouth = mouth;
        this.sinking = sinking;
        this.places = places;
        this.warmFrom = warmFrom;
        this.warmTo = warmTo;
        this.meltFrom = meltFrom;
        this.melting = melting;
        this.gap = gap;
    }

    /**
     * Gives which input an item is.
     *
     * @param item number of the item, 0 to 3
     * @param first whether something comes from the first input slot
     * @param second whether something comes from the second input slot
     * @return number of the input slot, 0 or 1
     */
    static int input(int item, boolean first, boolean second) {
        return second && (!first || item == SECOND) ? 1 : 0;
    }

    /**
     * Gives how much of an item has not melted.
     *
     * @param time point in the run, 0 to 1
     * @param item number of the item, 0 to 3
     * @return size compared to the start, 1 to 0
     */
    float left(float time, int item) {
        float from = meltFrom + gap * item;
        return 1 - MachineRenderer.part(time, from, from + melting);
    }

    /**
     * Gives the glow that lies over the items.
     *
     * @param time point in the run, 0 to 1
     * @param color colours of the melt
     * @return colour as 0xAARRGGBB
     */
    int veil(float time, MeltColor color) {
        int alpha = Math.round(255 * HOTTEST * MachineRenderer.part(time, warmFrom, warmTo));
        return alpha << 24 | MachineRenderer.mix(color.melt(), color.hot(), 0.35F);
    }

    /**
     * Gives the icons to show in the window.
     *
     * @param time point in the run, 0 to 1
     * @param first whether something comes from the first input slot
     * @param second whether something comes from the second input slot
     * @return the visible icons in the order they are thrown
     */
    List<ThrownItems.Thrown> at(float time, boolean first, boolean second) {
        List<ThrownItems.Thrown> found = new ArrayList<>();
        for (int item = 0; item < COUNT; item++) {
            float fly = ThrownItems.flight(time, item);
            float left = left(time, item);
            if (left <= 0 || fly <= 0) {
                continue;
            }
            int input = input(item, first, second);
            float over = Math.min(1, fly / MOUTH);
            float fall = Math.max(0, (fly - MOUTH) / (1 - MOUTH));
            float end = MachineLayout.SMELTER.pictureY() + places[item][1]
                    + sinking * Math.max(0, time - ThrownItems.landing(item));
            float y = Mth.lerp(over, SLOTS[input][1], mouth) - ARCS[input] * over * (1 - over)
                    + (end - mouth) * fall * fall;
            found.add(new ThrownItems.Thrown(input, Mth.lerp(over, SLOTS[input][0], middle + places[item][0]), y,
                    (ICON - 6 * over) * left));
        }
        return found;
    }

    /**
     * Draws the icons and the melt in front of them.
     *
     * @param graphics graphics to draw with
     * @param left left edge of the window
     * @param top top edge of the window
     * @param picture picture of the machine, already drawn
     * @param run what the machine does
     * @param time point in the run, 0 to 1
     */
    void draw(GuiGraphics graphics, int left, int top, MachinePicture picture, MachineRun run, float time) {
        List<ThrownItems.Thrown> items = at(time, run.primary() != Items.AIR, run.secondary() != Items.AIR);
        if (items.isEmpty()) {
            return;
        }
        int veil = veil(time, MeltColor.of(run.tint()));
        float brightness = MachinePicture.brightness(run);
        graphics.setColor(brightness, brightness, brightness, 1);
        for (ThrownItems.Thrown thrown : items) {
            Item item = thrown.input() == 0 ? run.primary() : run.secondary();
            WarmItem.icon(graphics, item, left + thrown.x(), top + thrown.y(), HEIGHT, thrown.size(), veil);
        }
        graphics.setColor(brightness, brightness, brightness, COVER);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, COVER_HEIGHT);
        picture.cover(graphics, left + MachineLayout.SMELTER.pictureX(), top + MachineLayout.SMELTER.pictureY(), 0,
                picture.surface(), MachineLayout.PICTURE_SIZE);
        graphics.pose().popPose();
        graphics.setColor(1, 1, 1, 1);
    }
}
