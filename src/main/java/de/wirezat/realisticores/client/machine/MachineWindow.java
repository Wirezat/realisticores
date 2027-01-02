package de.wirezat.realisticores.client.machine;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.machine.MachineBlockEntity;
import de.wirezat.realisticores.machine.MachineMenu;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.machine.MeltColor;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;

/**
 * Window of a machine: a moving picture of its inside, a bar for the progress and a flame for the fuel.
 *
 * @param <T> menu of the machine
 */
public abstract class MachineWindow<T extends AbstractContainerMenu & MachineMenu> extends AbstractContainerScreen<T> {
    protected static final int DIAMOND = 0xFF36CFC4;
    private static final int[] DIAMOND_BAR = {DIAMOND, 0xFF7FF0E2, 0xFFC8FFF6};
    private static final int WINDOW_HEIGHT = 178;
    private static final int BAR_HEIGHT = 58;
    private static final int NOTCH = 14;
    private static final int FLAME_SIZE = 14;
    private static final int FLAMES = 8;
    private static final int SHEET_FLAME_X = 176;
    private static final int TICKS = 20;

    private final MachinePicture picture;

    /**
     * Creates the window.
     *
     * @param menu menu of the machine
     * @param inventory player inventory
     * @param title title shown above the slots
     * @param machine block id of the machine
     */
    protected MachineWindow(T menu, Inventory inventory, Component title, String machine) {
        super(menu, inventory, title);
        imageHeight = WINDOW_HEIGHT;
        inventoryLabelY = imageHeight - 94;
        picture = new MachinePicture(machine, "window");
    }

    /**
     * Gives the places in this window.
     *
     * @return the places
     */
    public MachineLayout layout() {
        return MachineLayout.of(picture.machine());
    }

    /**
     * Gives the time a run still needs.
     *
     * @param progress ticks the run has taken so far
     * @param total ticks the run needs
     * @return minutes and seconds, rounded up to seconds
     */
    static String remaining(int progress, int total) {
        int seconds = Math.ceilDiv(total - progress, TICKS);
        return String.format(Locale.ROOT, "%d:%02d", seconds / 60, seconds % 60);
    }

    /**
     * Gives how far the progress bar is filled.
     *
     * @param progress ticks the run has taken so far
     * @param total ticks the run needs
     * @return filled height in pixels, 0 to 58
     */
    static int barHeight(int progress, int total) {
        return total == 0 ? 0 : BAR_HEIGHT * progress / total;
    }

    /**
     * Gives the texture of the empty window of a machine.
     *
     * @param machine block id of the machine
     * @return place of the PNG file
     */
    public static ResourceLocation sheet(String machine) {
        return ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID,
                "textures/gui/container/" + machine + ".png");
    }

    /**
     * Draws the picture, the progress bar and the flame of the fuel into an empty window.
     *
     * @param graphics graphics to draw with
     * @param left left edge of the window
     * @param top top edge of the window
     * @param picture picture of the machine
     * @param run what the machine does, with the progress to show
     * @param flame height of the flame in pixels, 0 without fire
     */
    public static void draw(GuiGraphics graphics, int left, int top, MachinePicture picture, MachineRun run,
            int flame) {
        draw(graphics, left, top, picture, run, flame, Optional.empty());
    }

    /**
     * Draws the picture, the progress bar and the flame of the fuel into an empty window.
     *
     * @param graphics graphics to draw with
     * @param left left edge of the window
     * @param top top edge of the window
     * @param picture picture of the machine
     * @param run what the machine does, with the progress to show
     * @param flame height of the flame in pixels, 0 without fire
     * @param star how the captive nether star looks, empty if it hangs still or there is none
     */
    static void draw(GuiGraphics graphics, int left, int top, MachinePicture picture, MachineRun run, int flame,
            Optional<StarPose> star) {
        MachineLayout layout = MachineLayout.of(picture.machine());
        float time = picture.share(run.progress(), run.total());
        picture.draw(graphics, left + layout.pictureX(), top + layout.pictureY(), layout.pictureWidth(), run,
                time, flame > 0);
        if (picture.machine().equals(MachinePicture.FORGE)) {
            StarCage.draw(graphics, left, top, run, star, flame > 0);
            if (run.state() != MachineRun.State.IDLE) {
                float brightness = MachinePicture.brightness(run);
                graphics.setColor(brightness, brightness, brightness, 1);
                ThrownItems.draw(graphics, left, top, run, time);
                graphics.setColor(1, 1, 1, 1);
            }
        } else if (picture.machine().equals(MachinePicture.PRESS) && run.state() != MachineRun.State.IDLE) {
            PressCore.draw(graphics, left, top, picture, run, time);
        } else if (run.state() != MachineRun.State.IDLE) {
            MeltingItems items = picture.machine().equals("crucible") ? MeltingItems.CRUCIBLE
                    : MeltingItems.SHAFT_FURNACE;
            items.draw(graphics, left, top, picture, run, time);
        }
        if (flame > 0) {
            int row = MachinePicture.clock() % FLAMES * FLAME_SIZE + FLAME_SIZE - flame;
            graphics.blit(sheet(picture.machine()), left + layout.flameX(),
                    top + layout.flameY() + FLAME_SIZE - flame, SHEET_FLAME_X, row, FLAME_SIZE, flame);
        }
        if (run.state() != MachineRun.State.IDLE) {
            int[] tones = DIAMOND_BAR;
            if (!picture.machine().equals(MachinePicture.PRESS)) {
                MeltColor color = MeltColor.of(run.tint());
                tones = new int[] {0xFF000000 | color.melt(),
                        0xFF000000 | MachineRenderer.mix(color.melt(), color.hot(), 0.5F), 0xFF000000 | color.hot()};
            }
            bar(graphics, left + layout.barX(), top + layout.pictureY(), layout.barWidth(),
                    barHeight(run.progress(), run.total()), tones);
        }
    }

    /**
     * Fills the progress bar from the bottom and leaves out its notches.
     *
     * @param graphics graphics to draw with
     * @param left left edge of the frame of the bar
     * @param top top edge of the frame of the bar
     * @param width width of the bar with its frame
     * @param height filled height in pixels
     * @param tones colours of the filling from dark to light as 0xAARRGGBB
     */
    private static void bar(GuiGraphics graphics, int left, int top, int width, int height, int[] tones) {
        int clock = MachinePicture.clock();
        graphics.drawManaged(() -> {
            for (int i = 1; i <= height; i++) {
                int y = top + BAR_HEIGHT + 1 - i;
                int notch = i % NOTCH == 0 && i < BAR_HEIGHT - 2 ? 1 : 0;
                boolean shine = i == height || (y - top + MachineLayout.PRESS.pictureY() + clock) % 16 < 2;
                graphics.fill(left + 1 + notch, y, left + width - 3, y + 1, tones[shine ? 2 : 1]);
                graphics.fill(left + width - 3, y, left + width - 1 - notch, y + 1, tones[shine ? 2 : 0]);
            }
        });
    }

    /**
     * Gives what the machine does, with the progress the menu knows.
     *
     * @return the run
     */
    protected MachineRun run() {
        return menu.machine().clock().run().at(menu.progress(), menu.total());
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(sheet(picture.machine()), leftPos, topPos, 0, 0, imageWidth, imageHeight);
        draw(graphics, leftPos, topPos, picture, run(), menu.litProgress(FLAME_SIZE), star());
    }

    /**
     * Gives how the captive nether star looks, the same as in the block.
     *
     * @return the pose, empty if the star hangs still or there is none
     */
    private Optional<StarPose> star() {
        MachineBlockEntity machine = menu.machine();
        MachineRun run = machine.clock().run();
        long gameTime = machine.getLevel().getGameTime();
        float partialTick = Minecraft.getInstance().getTimer().getGameTimeDeltaPartialTick(false);
        float share = run.total() == 0 ? 0 : machine.clock().progress(gameTime, partialTick) / run.total();
        return Stars.of(machine, gameTime).map(mind -> mind.pose(run, share, partialTick));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        MachineRun run = run();
        MachineLayout layout = layout();
        if (run.state() != MachineRun.State.IDLE && isHovering(layout.barX(), layout.pictureY(), layout.barWidth(),
                MachineLayout.PICTURE_SIZE, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable("gui.realisticores.machine.time_left",
                    remaining(run.progress(), run.total())), mouseX, mouseY);
        }
    }

    @Override
    public void removed() {
        super.removed();
        picture.close();
    }
}
