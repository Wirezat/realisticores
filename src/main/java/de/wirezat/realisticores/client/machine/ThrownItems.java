package de.wirezat.realisticores.client.machine;

import com.mojang.blaze3d.systems.RenderSystem;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.smelter.SmelterMenu;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The four ores that jump from the input slots of the phlegethon forge into its pan and burn there. */
public final class ThrownItems {
    private static final float[][] PLACES = {{-6, 0}, {6, 0}, {0, 1}, {0, -4}};
    static final float[][] SLOTS = {{SmelterMenu.INPUT_X + 8, SmelterMenu.PRIMARY_Y + 8},
            {SmelterMenu.INPUT_X + 8, SmelterMenu.SECONDARY_Y + 8}};
    private static final float[] ARCS = {34, 68};
    private static final float FIRST_LANDING = 0.07F;
    private static final float GAP = 0.03F;
    private static final float FLIGHT = 0.065F;
    private static final float BURNT = 0.44F;
    private static final float PAN_X = 96;
    private static final int ICON = 16;
    private static final int ICON_HEIGHT = -60;
    private static final int COVER_HEIGHT = 110;
    private static final int COVER_FRAMES = 75;
    private static final int COLUMNS = 15;

    private ThrownItems() {
    }

    /**
     * An icon on its way or in the pan.
     *
     * @param input number of the input slot it comes from, 0 or 1
     * @param x column of its middle in the window in pixels
     * @param y row of its middle in the window in pixels
     * @param size edge length in pixels
     */
    record Thrown(int input, float x, float y, float size) {
    }

    /**
     * Gives when an item lands in the pan.
     *
     * @param item number of the item, 0 to 3
     * @return point in the run, 0 to 1
     */
    static float landing(int item) {
        return FIRST_LANDING + GAP * item;
    }

    /**
     * Gives how much of the items the fire has left.
     *
     * @param time point in the run, 0 to 1
     * @return size compared to the start, 1 to 0
     */
    static float left(float time) {
        return 1 - MachineRenderer.part(time, 0.3F, BURNT);
    }

    /**
     * Gives how far an item has flown.
     *
     * @param time point in the run, 0 to 1
     * @param item number of the item, 0 to 3
     * @return share of the way, 0 in the slot to 1 in the pan
     */
    static float flight(float time, int item) {
        return Mth.clamp((time - landing(item)) / FLIGHT + 1, 0, 1);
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
        return second && (!first || item % 2 == 1) ? 1 : 0;
    }

    /**
     * Gives the icons to show.
     *
     * @param time point in the run, 0 to 1
     * @param first whether something comes from the first input slot
     * @param second whether something comes from the second input slot; with both they take turns
     * @return the visible icons in the order they are thrown
     */
    static List<Thrown> at(float time, boolean first, boolean second) {
        List<Thrown> found = new ArrayList<>();
        float left = left(time);
        float rim = 34 + Math.round(24 * MachineRenderer.part(time, 0.17F, 0.27F));
        for (int item = 0; item < PLACES.length; item++) {
            float fly = flight(time, item);
            if (left <= 0 || fly <= 0) {
                continue;
            }
            int input = input(item, first, second);
            float arc = ARCS[input] * fly * (1 - fly);
            found.add(new Thrown(input, Mth.lerp(fly, SLOTS[input][0], PAN_X + PLACES[item][0]),
                    Mth.lerp(fly, SLOTS[input][1], rim + PLACES[item][1]) - arc, (ICON - 8 * fly) * left));
        }
        return found;
    }

    /**
     * Draws the icons and the grate, pan and fire in front of them until they are burnt.
     *
     * @param graphics graphics to draw with
     * @param left left edge of the window
     * @param top top edge of the window
     * @param run what the forge does
     * @param time point in the run, 0 to 1
     */
    static void draw(GuiGraphics graphics, int left, int top, MachineRun run, float time) {
        if (time >= BURNT) {
            return;
        }
        for (Thrown thrown : at(time, run.primary() != Items.AIR, run.secondary() != Items.AIR)) {
            Item item = thrown.input() == 0 ? run.primary() : run.secondary();
            graphics.pose().pushPose();
            graphics.pose().translate(left + thrown.x() - thrown.size() / 2, top + thrown.y() - thrown.size() / 2,
                    ICON_HEIGHT);
            graphics.pose().scale(thrown.size() / ICON, thrown.size() / ICON, 1);
            graphics.renderItem(new ItemStack(item), 0, 0);
            graphics.pose().popPose();
        }
        ResourceLocation cover = ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID,
                "textures/gui/machine/phlegethon_forge" + (run.star() ? "_star" : "") + "_front.png");
        int frame = (int) (time * MachinePicture.FRAMES);
        graphics.pose().pushPose();
        graphics.pose().translate(0, 0, COVER_HEIGHT);
        RenderSystem.enableBlend();
        graphics.blit(cover, left + MachineLayout.SMELTER.pictureX(), top + MachineLayout.SMELTER.pictureY(),
                frame % COLUMNS * MachineSheets.WIDTH, frame / COLUMNS * MachineSheets.HEIGHT, MachineSheets.WIDTH,
                MachineSheets.HEIGHT, COLUMNS * MachineSheets.WIDTH, COVER_FRAMES / COLUMNS * MachineSheets.HEIGHT);
        RenderSystem.disableBlend();
        graphics.pose().popPose();
    }
}
