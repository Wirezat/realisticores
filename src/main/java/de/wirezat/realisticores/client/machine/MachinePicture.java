package de.wirezat.realisticores.client.machine;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.machine.MeltColor;
import de.wirezat.realisticores.machine.PressPhase;
import java.util.Locale;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Items;

/** The moving picture in the window of a machine, coloured by what the machine works on. */
public final class MachinePicture implements AutoCloseable {
    static final String PRESS = "crystal_press";
    static final String FORGE = "phlegethon_forge";
    static final int FRAMES = 150;
    private static final int IDLE_FRAMES = 30;
    private static final int PER_SECOND = 15;
    private static final int CLOCK_LOOP = 240;
    private static final float DIMMED = 0.6F;
    private static final int INSIDE = 51;
    private static final int MELT = 60;

    private final String machine;
    private final ResourceLocation place;
    private final ResourceLocation frontPlace;
    private final int[] pixels = new int[MachineSheets.WIDTH * MachineSheets.HEIGHT];
    private final int[] front;
    private DynamicTexture texture;
    private DynamicTexture frontTexture;
    private Shown shown;
    private int surface;

    /**
     * Creates the picture.
     *
     * @param machine block id of the machine
     * @param user what the picture is for, two pictures of a machine need different users
     */
    public MachinePicture(String machine, String user) {
        this.machine = machine;
        this.place = ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "machine/" + machine + "_" + user);
        this.frontPlace = place.withSuffix("_front");
        this.front = machine.equals(PRESS) ? new int[pixels.length] : null;
    }

    /**
     * What the texture shows.
     *
     * @param sheet name of the picture sheet
     * @param frame number of the picture in it
     * @param run state, colours and yield, without the progress
     * @param clock number of the picture counted by time, 0 if the picture only follows the progress
     */
    private record Shown(String sheet, int frame, MachineRun run, int clock) {
    }

    /**
     * Counts pictures by time.
     *
     * @return number of the picture, starts again after 16 seconds
     */
    static int clock() {
        return (int) Math.floorMod(Util.getMillis() * PER_SECOND / 1000, (long) CLOCK_LOOP);
    }

    /**
     * Draws the picture.
     *
     * @param graphics graphics to draw with
     * @param x left edge
     * @param y top edge
     * @param width columns to show
     * @param run what the machine does
     * @param progress share of the run that is done, 0 to 1
     * @param lit whether fuel burns
     */
    void draw(GuiGraphics graphics, int x, int y, int width, MachineRun run, float progress, boolean lit) {
        Shown now = look(run, progress, lit);
        if (texture == null) {
            texture = new DynamicTexture(MachineSheets.WIDTH, MachineSheets.HEIGHT, false);
            Minecraft.getInstance().getTextureManager().register(place, texture);
            if (front != null) {
                frontTexture = new DynamicTexture(MachineSheets.WIDTH, MachineSheets.HEIGHT, false);
                Minecraft.getInstance().getTextureManager().register(frontPlace, frontTexture);
            }
            shown = null;
        }
        if (!now.equals(shown)) {
            paint(now);
            shown = now;
        }
        float brightness = brightness(run);
        graphics.setColor(brightness, brightness, brightness, 1);
        graphics.blit(place, x, y, 0, 0, width, MachineSheets.HEIGHT, MachineSheets.WIDTH,
                MachineSheets.HEIGHT);
        graphics.setColor(1, 1, 1, 1);
    }

    /**
     * Draws a part of the picture once more, over what has been drawn on it since.
     *
     * @param graphics graphics to draw with, its colour sets the opacity
     * @param x left edge of the whole picture
     * @param y top edge of the whole picture
     * @param column first column of the part
     * @param row first row of the part, which reaches down to the lower edge
     * @param width width of the part in pixels
     */
    void cover(GuiGraphics graphics, int x, int y, int column, int row, int width) {
        RenderSystem.enableBlend();
        graphics.blit(place, x + column, y + row, column, row, width, MachineSheets.HEIGHT - row, MachineSheets.WIDTH,
                MachineSheets.HEIGHT);
        RenderSystem.disableBlend();
    }

    /**
     * Draws what lies in front of the items in the press.
     *
     * @param graphics graphics to draw with
     * @param x left edge of the picture
     * @param y top edge of the picture
     */
    void front(GuiGraphics graphics, int x, int y) {
        RenderSystem.enableBlend();
        graphics.blit(frontPlace, x, y, 0, 0, MachineSheets.WIDTH, MachineSheets.HEIGHT, MachineSheets.WIDTH,
                MachineSheets.HEIGHT);
        RenderSystem.disableBlend();
    }

    /**
     * Gives the number of the picture for a point in the run.
     *
     * @param progress share of the run that is done, 0 to 1
     * @return number from 0 to 149
     */
    static int frame(float progress) {
        return Mth.clamp((int) (progress * FRAMES), 0, FRAMES - 1);
    }

    /**
     * Gives where the melt inside the machine starts.
     *
     * @return uppermost row with melt, the height of the picture without any
     */
    int surface() {
        return surface;
    }

    /**
     * Gives how bright a run is shown.
     *
     * @param run what the machine does
     * @return brightness from 0 to 1, lower while the run waits for fuel
     */
    static float brightness(MachineRun run) {
        return run.state() == MachineRun.State.PAUSED ? DIMMED : 1;
    }

    /**
     * Chooses what to show.
     *
     * @param run what the machine does
     * @param progress share of the run that is done, 0 to 1
     * @param lit whether fuel burns
     * @return the look of the picture
     */
    private Shown look(MachineRun run, float progress, boolean lit) {
        boolean press = machine.equals(PRESS);
        boolean idle = run.state() == MachineRun.State.IDLE
                || run.state() == MachineRun.State.COOLING && !Tap.holdsBack(run);
        if (idle && machine.equals(FORGE)) {
            return new Shown(fire(machine, run) + (lit ? "_ready" : "_idle"), clock() % IDLE_FRAMES, MachineRun.IDLE,
                    0);
        }
        if (idle) {
            return new Shown(machine + "_idle", lit && !press ? 1 + clock() % IDLE_FRAMES : 0, MachineRun.IDLE, 0);
        }
        boolean twice = (machine.equals("crucible") || machine.equals(FORGE)) && run.byproduct() != Items.AIR;
        String sheet = twice ? machine + "_byproduct" : machine;
        MachineRun still = run.at(0, 0);
        return new Shown(sheet, frame(progress), still,
                press && run.state() == MachineRun.State.RUNNING ? clock() : 0);
    }

    /**
     * Chooses the sheet for the colour of the fire.
     *
     * @param sheet name of the sheet without a star
     * @param run what the machine does
     * @return name of the sheet
     */
    private static String fire(String sheet, MachineRun run) {
        return run.star() ? sheet + "_star" : sheet;
    }

    /**
     * Puts the picture together and hands it to the graphics card.
     *
     * @param look what to show
     */
    private void paint(Shown look) {
        compose(look);
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = FastColor.ARGB32.opaque(pixels[i]);
        }
        upload(texture, pixels);
        if (front != null) {
            upload(frontTexture, front);
        }
    }

    /**
     * Hands pixels to the graphics card.
     *
     * @param target texture they go to
     * @param colors colours as 0xAARRGGBB, row by row
     */
    private static void upload(DynamicTexture target, int[] colors) {
        NativeImage image = target.getPixels();
        for (int i = 0; i < colors.length; i++) {
            image.setPixelRGBA(i % MachineSheets.WIDTH, i / MachineSheets.WIDTH,
                    FastColor.ABGR32.fromArgb32(colors[i]));
        }
        target.upload();
    }

    /**
     * Puts the picture together.
     *
     * @param look what to show
     */
    private void compose(Shown look) {
        MachineRun run = look.run();
        if (run.state() == MachineRun.State.IDLE) {
            copy(look.sheet(), look.frame());
            return;
        }
        copy(fire(look.sheet(), run) + "_run", look.frame());
        MeltColor color = MeltColor.of(run.tint());
        if (machine.equals(PRESS)) {
            float pulse = 0.9F + 0.1F * Mth.sin(look.clock() * Mth.PI / 20);
            melt(look.sheet() + "_melt", look.frame(), new MeltColor(MachineRenderer.mix(0, color.melt(), pulse),
                    MachineRenderer.mix(0, color.glow(), pulse)));
            PressCore.paint(pixels, front, look.frame() / (float) FRAMES, PressCore.many(run),
                    run.seed() != Items.AIR, color, look.clock());
            return;
        }
        melt(look.sheet() + "_melt", look.frame(), color);
        surface = surface(MachineSheets.pixels(sheet(look.sheet() + "_melt")), look.frame());
        if (run.byproduct() != Items.AIR) {
            melt(look.sheet() + "_byproduct_melt", look.frame(), MeltColor.of(run.byproduct()));
        }
    }

    /**
     * Finds the uppermost row with melt inside the machine.
     *
     * @param sheet pixels of the sheet with the melt
     * @param frame number of the picture
     * @return the row, the height of the picture without any
     */
    private static int surface(int[] sheet, int frame) {
        for (int y = 0; y < MachineSheets.HEIGHT; y++) {
            for (int x = 0; x < INSIDE; x++) {
                if ((sheet[MachineSheets.index(sheet, frame, x, y)] >> 16 & 255) > MELT) {
                    return y;
                }
            }
        }
        return MachineSheets.HEIGHT;
    }

    /**
     * Copies a picture out of a sheet.
     *
     * @param name name of the sheet
     * @param frame number of the picture
     */
    private void copy(String name, int frame) {
        int[] sheet = MachineSheets.pixels(sheet(name));
        for (int y = 0; y < MachineSheets.HEIGHT; y++) {
            System.arraycopy(sheet, MachineSheets.index(sheet, frame, 0, y), pixels, y * MachineSheets.WIDTH,
                    MachineSheets.WIDTH);
        }
    }

    /**
     * Adds a coloured melt to the picture.
     *
     * @param name name of the sheet with the melt
     * @param frame number of the picture
     * @param color colours of the melt
     */
    private void melt(String name, int frame, MeltColor color) {
        int[] sheet = MachineSheets.pixels(sheet(name));
        for (int i = 0; i < pixels.length; i++) {
            int layer = sheet[MachineSheets.index(sheet, frame, i % MachineSheets.WIDTH, i / MachineSheets.WIDTH)]
                    & MachineRenderer.WHITE;
            if (layer != 0) {
                pixels[i] = color.mix(pixels[i], layer);
            }
        }
    }

    /**
     * Gives the place of a picture sheet.
     *
     * @param name name of the sheet
     * @return place of the PNG file
     */
    private static ResourceLocation sheet(String name) {
        return ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "textures/gui/machine/" + name + ".png");
    }

    /**
     * Gives how a crystal press moves or a smelter runs at some progress.
     *
     * @param run what the machine does, with the progress to show
     * @return share of the picture sheet that has passed, 0 to 1
     */
    float share(MachineRun run) {
        int progress = run.progress();
        int total = run.total();
        if (total == 0 && run.state() != MachineRun.State.COOLING) {
            return 0;
        }
        return machine.equals(PRESS) ? PressPhase.of(progress, total)
                : Tap.valueOf(machine.toUpperCase(Locale.ROOT)).point(run, total == 0 ? 0 : (float) progress / total);
    }

    /**
     * Gives the block id of the machine.
     *
     * @return the id
     */
    String machine() {
        return machine;
    }

    @Override
    public void close() {
        if (texture != null) {
            Minecraft.getInstance().getTextureManager().release(place);
            texture = null;
            if (front != null) {
                Minecraft.getInstance().getTextureManager().release(frontPlace);
            }
        }
    }
}
