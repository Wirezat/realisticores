package de.wirezat.realisticores.client.machine;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.time.Duration;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/** Keeps the picture sheets of the machine windows while they are in use. */
public final class MachineSheets {
    static final int WIDTH = 102;
    static final int HEIGHT = 60;
    private static final int COLUMNS = 15;
    private static final Cache<ResourceLocation, int[]> SHEETS =
            CacheBuilder.newBuilder().expireAfterAccess(Duration.ofSeconds(60)).softValues().build();

    private MachineSheets() {
    }

    /**
     * Gives the pixels of a sheet, read from the resource packs if needed.
     *
     * @param sheet place of the PNG file
     * @return colours as 0xAARRGGBB, row by row
     */
    static int[] pixels(ResourceLocation sheet) {
        int[] pixels = SHEETS.getIfPresent(sheet);
        if (pixels == null) {
            pixels = read(sheet);
            SHEETS.put(sheet, pixels);
        }
        return pixels;
    }

    /**
     * Gives the place of a pixel of one picture in its sheet.
     *
     * @param sheet pixels of the sheet
     * @param frame number of the picture
     * @param x column in the picture
     * @param y row in the picture
     * @return index of the pixel
     */
    static int index(int[] sheet, int frame, int x, int y) {
        int width = Math.min(COLUMNS * WIDTH, sheet.length / HEIGHT);
        return (frame / COLUMNS * HEIGHT + y) * width + frame % COLUMNS * WIDTH + x;
    }

    /** Drops all sheets. */
    public static void forget() {
        SHEETS.invalidateAll();
    }

    /**
     * Reads a sheet.
     *
     * @param sheet place of the PNG file
     * @return colours as 0xAARRGGBB, row by row
     */
    private static int[] read(ResourceLocation sheet) {
        try (InputStream stream = Minecraft.getInstance().getResourceManager().open(sheet);
                NativeImage image = NativeImage.read(stream)) {
            int[] pixels = image.getPixelsRGBA();
            for (int i = 0; i < pixels.length; i++) {
                pixels[i] = FastColor.ABGR32.fromArgb32(pixels[i]);
            }
            return pixels;
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }
}
