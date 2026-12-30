package de.wirezat.realisticores.client.book;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.book.BookView.PageView;
import de.wirezat.realisticores.book.PastedMap;
import de.wirezat.realisticores.book.Wash;
import de.wirezat.realisticores.client.PanScreen;
import de.wirezat.realisticores.survey.SearchRing;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.Nullable;

/** The map of an occurrence: the glued map or bare paper, with the washes, flags and marks on it. */
final class PlaceSheet {
    private static final int SIZE = BookCanvas.TEXT_WIDTH;
    private static final int BORDER = 6;
    private static final int INNER = SIZE - 2 * BORDER;
    private static final int MAP_PIXELS = 128;
    private static final int DECORATION = 8;
    private static final int RING_DOTS = 24;
    private static final int PAPER_COLOR = 0xF4E8C8;
    private static final int UNKNOWN_GRAIN = 0x6C7F93;
    private static final int[] SCALE_STEPS = {50, 100, 200, 500};
    private static final ResourceLocation BACKGROUND =
            ResourceLocation.withDefaultNamespace("textures/map/map_background.png");
    private static final ResourceLocation CROSS = decoration("red_x");
    private static final ResourceLocation FLAG = decoration("yellow_banner");
    private static final ResourceLocation PLAYER = decoration("player");
    private static final ResourceLocation RING = ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID,
            "textures/map/decorations/search_ring.png");
    private static final Map<String, Integer> COLORS = Map.ofEntries(Map.entry("pyrope", 0xA3283A),
            Map.entry("chromite", 0x3B3B46), Map.entry("ilmenite", 0x6A5A78), Map.entry("diamond", 0x2AA5B5),
            Map.entry("cassiterite", 0x8A5A2B), Map.entry("topaz", 0xE08A1E), Map.entry("wolframite", 0x20303A),
            Map.entry("meteoric_iron", 0x7D8790), Map.entry("magnetite", 0x4A4F57), Map.entry("hematite", 0x8E3B2F),
            Map.entry("pyrolusite", 0x1D1D25), Map.entry("native_platinum", 0x93A6A0),
            Map.entry("osmiridium", 0x4D7396), Map.entry("gold", 0xE8B400), Map.entry("cinnabar", 0xE02C1C),
            Map.entry("galena", 0x6C7F93), Map.entry("tourmaline", 0x2D7A4F), Map.entry("chalcopyrite", 0xA8842A),
            Map.entry("starrite", 0x7A5FD0), Map.entry("quadrillum", 0x8B8F96), Map.entry("adamantite", 0x59616B),
            Map.entry("truesilver", 0xA9D3DD));

    private final BookCanvas canvas;
    private final int left;
    private final int top;
    private final Frame frame;

    /**
     * The part of the world the sheet shows.
     *
     * @param x world X of the middle
     * @param z world Z of the middle
     * @param span width in blocks
     */
    private record Frame(double x, double z, double span) {
        private static final int LEAST = 300;

        /**
         * Frames a page: its map if that shows everything, else all marks together with the map.
         *
         * @param page the page
         * @return the frame
         */
        static Frame of(PageView page) {
            List<BlockPos> marks = Stream.concat(page.washes().stream().map(Wash::pos), page.finds().stream()).toList();
            List<double[]> points = new ArrayList<>();
            marks.forEach(pos -> points.add(new double[] {pos.getX(), pos.getZ()}));
            if (page.map().isPresent()) {
                PastedMap map = page.map().get();
                double half = MAP_PIXELS / 2.0 * (1 << map.scale());
                if (marks.stream().allMatch(pos -> Math.abs(pos.getX() - map.x()) <= half
                        && Math.abs(pos.getZ() - map.z()) <= half)) {
                    return new Frame(map.x(), map.z(), 2 * half);
                }
                points.add(new double[] {map.x() - half, map.z() - half});
                points.add(new double[] {map.x() + half, map.z() + half});
            }
            double west = points.stream().mapToDouble(point -> point[0]).min().orElse(0);
            double east = points.stream().mapToDouble(point -> point[0]).max().orElse(0);
            double north = points.stream().mapToDouble(point -> point[1]).min().orElse(0);
            double south = points.stream().mapToDouble(point -> point[1]).max().orElse(0);
            return new Frame((west + east) / 2, (north + south) / 2, Math.max(LEAST,
                    Math.max(east - west, south - north) * 1.25 + 40));
        }
    }

    private PlaceSheet(BookCanvas canvas, int x, int y, Frame frame) {
        this.canvas = canvas;
        this.left = x + BORDER;
        this.top = y + BORDER;
        this.frame = frame;
    }

    /**
     * Draws the map of an occurrence.
     *
     * @param canvas canvas to draw on
     * @param page the page of the occurrence
     * @param blanks washes without grains
     * @param lit the wash to highlight, null for none
     * @param x left edge in pixels
     * @param y top edge in pixels
     */
    static void draw(BookCanvas canvas, PageView page, List<BlockPos> blanks, @Nullable BlockPos lit, int x, int y) {
        PlaceSheet sheet = new PlaceSheet(canvas, x, y, Frame.of(page));
        if (page.map().isPresent()) {
            canvas.graphics.blit(BACKGROUND, x, y, SIZE, SIZE, 0, 0, 64, 64, 64, 64);
            sheet.map(page.map().get());
        } else {
            canvas.rect(x, y, SIZE, SIZE, 0xCDB98C);
            canvas.rect(x + 1, y + 1, SIZE - 2, SIZE - 2, PAPER_COLOR);
        }
        canvas.graphics.pose().pushPose();
        canvas.graphics.pose().translate(0, 0, 2);
        page.map().flatMap(PastedMap::mark).ifPresent(sheet::mark);
        blanks.forEach(sheet::blank);
        page.washes().forEach(wash -> sheet.wash(wash, wash.pos().equals(lit)));
        page.finds().forEach(sheet::flag);
        sheet.player();
        if (page.map().isEmpty()) {
            sheet.scaleBar();
        }
        canvas.graphics.pose().popPose();
    }

    /**
     * Lists the grains of a wash, the most plentiful first.
     *
     * @param wash the wash
     * @return indicator ids
     */
    static List<String> grains(Wash wash) {
        return wash.grains().tenths().entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue(Comparator.reverseOrder())
                        .thenComparing(Map.Entry.comparingByKey()))
                .map(Map.Entry::getKey).toList();
    }

    /**
     * Describes a wash.
     *
     * @param wash the wash
     * @return a tooltip line per grain and one for the position
     */
    static List<Component> describe(Wash wash) {
        List<Component> lines = new ArrayList<>();
        grains(wash).forEach(grain -> lines.add(BookIcons.grain(grain).getHoverName().copy().append(" ")
                .append(PanScreen.grams(wash.grains().get(grain)))));
        lines.add(position(wash.pos()));
        return lines;
    }

    private static Component position(BlockPos pos) {
        return BookCanvas.soft(Component.translatable("book.realisticores.place.position", pos.getX(), pos.getZ()));
    }

    private static ResourceLocation decoration(String name) {
        return ResourceLocation.withDefaultNamespace("textures/map/decorations/" + name + ".png");
    }

    private double scale() {
        return INNER / frame.span();
    }

    private int screenX(double x) {
        return (int) Math.round((x - frame.x()) * scale() + left + INNER / 2.0);
    }

    private int screenY(double z) {
        return (int) Math.round((z - frame.z()) * scale() + top + INNER / 2.0);
    }

    private boolean inside(int x, int y, int margin) {
        return x >= left + margin && x < left + INNER - margin && y >= top + margin && y < top + INNER - margin;
    }

    private void decorate(ResourceLocation texture, int x, int y, int size) {
        canvas.graphics.blit(texture, x - size / 2, y - size / 2, size, size, 0, 0, DECORATION, DECORATION,
                DECORATION, DECORATION);
    }

    /**
     * Draws the terrain of the glued map, on paper if the frame is wider.
     *
     * @param map the map
     */
    private void map(PastedMap map) {
        double span = MAP_PIXELS * (1 << map.scale());
        int x = screenX(map.x() - span / 2);
        int y = screenY(map.z() - span / 2);
        float size = (float) (span * scale());
        canvas.graphics.enableScissor(left, top, left + INNER, top + INNER);
        if (frame.span() > span) {
            canvas.rect(left, top, INNER, INNER, PAPER_COLOR);
            canvas.rect(x - 1, y - 1, Math.round(size) + 2, Math.round(size) + 2, 0x9B8560);
            canvas.rect(x, y, Math.round(size), Math.round(size), 0xD6BE96);
        }
        Minecraft minecraft = Minecraft.getInstance();
        MapItemSavedData data = minecraft.level == null ? null : minecraft.level.getMapData(map.id());
        if (data != null) {
            canvas.graphics.pose().pushPose();
            canvas.graphics.pose().translate(x, y, 1);
            canvas.graphics.pose().scale(size / MAP_PIXELS, size / MAP_PIXELS, 1);
            minecraft.gameRenderer.getMapRenderer().render(canvas.graphics.pose(), canvas.graphics.bufferSource(),
                    map.id(), data, true, LightTexture.FULL_BRIGHT);
            canvas.graphics.flush();
            canvas.graphics.pose().popPose();
        }
        canvas.graphics.disableScissor();
    }

    /**
     * Draws the cross or ring of a survey map.
     *
     * @param mark the mark
     */
    private void mark(PastedMap.Mark mark) {
        int x = screenX(mark.x());
        int y = screenY(mark.z());
        if (mark.ring()) {
            for (int i = 0; i < RING_DOTS; i++) {
                double angle = 2 * Math.PI * i / RING_DOTS;
                decorate(RING, screenX(mark.x() + Math.cos(angle) * SearchRing.RADIUS),
                        screenY(mark.z() + Math.sin(angle) * SearchRing.RADIUS), DECORATION / 2);
            }
        } else {
            decorate(CROSS, x, y, DECORATION);
        }
        int reach = mark.ring() ? DECORATION : DECORATION / 2;
        canvas.add(new BookCanvas.Hit(x - reach, y - reach, 2 * reach, 2 * reach, List.of(Component.translatable(
                mark.ring() ? "book.realisticores.place.ring" : "book.realisticores.place.cross")), null, true));
    }

    private void blank(BlockPos pos) {
        int x = screenX(pos.getX());
        int y = screenY(pos.getZ());
        if (inside(x, y, 2)) {
            canvas.disc(x, y, 2, BookCanvas.INK);
            canvas.rect(x - 1, y - 1, 3, 3, PAPER_COLOR);
            canvas.hit(x - 3, y - 3, 7, 7, List.of(Component.translatable("book.realisticores.place.blank")), null);
        }
    }

    private void wash(Wash wash, boolean lit) {
        int x = screenX(wash.pos().getX());
        int y = screenY(wash.pos().getZ());
        String grain = grains(wash).getFirst();
        int radius = Math.min(4, 1 + (int) Math.round(Math.sqrt(wash.grains().get(grain) / 10.0) / 2.4));
        canvas.disc(x, y, radius + 1, lit ? BookCanvas.WHITE : BookCanvas.INK);
        canvas.disc(x, y, radius, COLORS.getOrDefault(grain, UNKNOWN_GRAIN));
        canvas.hit(x - radius - 1, y - radius - 1, 2 * radius + 3, 2 * radius + 3, describe(wash), null);
    }

    private void flag(BlockPos pos) {
        int x = screenX(pos.getX());
        int y = screenY(pos.getZ());
        decorate(FLAG, x, y - DECORATION / 2, DECORATION);
        canvas.hit(x - DECORATION / 2, y - DECORATION, DECORATION, DECORATION,
                List.of(Component.translatable("book.realisticores.place.flag"), position(pos)), null);
    }

    private void player() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player != null && minecraft.player.level().dimension() == Level.OVERWORLD) {
            int x = screenX(minecraft.player.getX());
            int y = screenY(minecraft.player.getZ());
            if (inside(x, y, 0)) {
                decorate(PLAYER, x, y, DECORATION);
            }
        }
    }

    private void scaleBar() {
        int step = SCALE_STEPS[SCALE_STEPS.length - 1];
        for (int i = SCALE_STEPS.length - 1; i >= 0; i--) {
            step = SCALE_STEPS[i] * scale() >= 16 ? SCALE_STEPS[i] : step;
        }
        int length = (int) Math.round(step * scale());
        int y = top + INNER - 2;
        canvas.rect(left, y, length, 1, BookCanvas.SOFT);
        canvas.rect(left, y - 2, 1, 3, BookCanvas.SOFT);
        canvas.rect(left + length, y - 2, 1, 3, BookCanvas.SOFT);
        canvas.text(Component.literal(step + " m"), left + length + 4, y - 5, BookCanvas.SOFT);
    }
}
