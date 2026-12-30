package de.wirezat.realisticores.client.book;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.book.BookView;
import de.wirezat.realisticores.client.book.BookContent.DepositNode;
import de.wirezat.realisticores.client.book.BookContent.Entry;
import de.wirezat.realisticores.client.book.BookContent.Spot;
import de.wirezat.realisticores.client.book.Place.Kind;
import java.util.List;
import java.util.function.ObjIntConsumer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.jetbrains.annotations.Nullable;

/** The overview: a map of all deposits and ores that can be dragged. */
final class NetView {
    static final int WIDTH = 268;
    static final int HEIGHT = 168;

    private static final ResourceLocation BACKGROUND =
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "textures/gui/book/net.png");
    private static final int NET_WIDTH = 616;
    private static final int NET_HEIGHT = 308;
    private static final int LINE_DOTS = 20;
    private static final int BIG = 13;
    private static final int SMALL = 10;
    private static final int LOCKED = 4;

    private double scrollX = (NET_WIDTH - WIDTH) / 2.0;
    private double scrollY = (NET_HEIGHT - HEIGHT) / 2.0;
    private boolean moved;

    /**
     * Moves the view.
     *
     * @param x pixels to the right
     * @param y pixels down
     */
    void scroll(double x, double y) {
        scrollX = Mth.clamp(scrollX + x, 0, NET_WIDTH - WIDTH);
        scrollY = Mth.clamp(scrollY + y, 0, NET_HEIGHT - HEIGHT);
        moved = true;
    }

    /**
     * Draws the visible part.
     *
     * @param canvas canvas to draw on
     * @param view what the player knows
     * @param left left edge in pixels
     * @param top top edge in pixels
     * @param over whether the mouse is over the visible part
     * @param open opens a chapter at an anchor, 0 for its start
     */
    void draw(BookCanvas canvas, BookView view, int left, int top, boolean over, ObjIntConsumer<Place> open) {
        BookContent content = BookContent.current();
        int x = left - (int) Math.round(scrollX);
        int y = top - (int) Math.round(scrollY);
        List<DepositNode> deposits = content.deposits().stream()
                .filter(node -> view.visibility().deposits().contains(node.id())).toList();
        List<Entry> entries = content.entries().stream().filter(entry -> BookPages.shown(entry, view)).toList();
        canvas.graphics.enableScissor(left, top, left + WIDTH, top + HEIGHT);
        canvas.graphics.blit(BACKGROUND, x, y, 0, 0, NET_WIDTH, NET_HEIGHT, NET_WIDTH, NET_HEIGHT);
        for (Entry entry : entries) {
            deposits.stream().filter(node -> node.id().equals(entry.deposit())).findFirst()
                    .ifPresent(node -> connect(canvas, entry, node, BookPages.known(entry, view), x, y));
        }
        deposits.forEach(node -> deposit(canvas, view, node, x, y, over, open));
        entries.forEach(entry -> entry(canvas, view, entry, x, y, over, open));
        special(canvas, content, "intro", Kind.INTRO, BookPages.text("intro.0.title"), Items.WRITABLE_BOOK, x, y, over,
                open);
        special(canvas, content, "history", Kind.HISTORY, BookPages.text("history.0.title"), Items.IRON_PICKAXE, x, y,
                over, open);
        unknown(canvas, view, content, x, y, over, open);
        canvas.graphics.disableScissor();
        if (!moved) {
            Component hint = BookPages.text("net.drag");
            canvas.graphics.pose().pushPose();
            canvas.graphics.pose().translate(0, 0, 250);
            canvas.rect(left, top + HEIGHT - 14, WIDTH, 14, 0x151A1D);
            canvas.graphics.drawString(canvas.font, hint, left + (WIDTH - canvas.font.width(hint)) / 2,
                    top + HEIGHT - 11, 0x93A3A9, true);
            canvas.graphics.pose().popPose();
        }
    }

    private static void connect(BookCanvas canvas, Entry entry, DepositNode node, boolean known, int x, int y) {
        int size = known ? 2 : 1;
        for (int i = 0; i <= LINE_DOTS; i++) {
            if (known || i % 3 == 0) {
                canvas.rect(x + Math.round(Mth.lerp((float) i / LINE_DOTS, entry.x(), node.x())),
                        y + Math.round(Mth.lerp((float) i / LINE_DOTS, entry.y(), node.y())), size, size,
                        known ? 0x8F6D33 : 0x40525B);
            }
        }
    }

    private static void deposit(BookCanvas canvas, BookView view, DepositNode node, int x, int y, boolean over,
            ObjIntConsumer<Place> open) {
        int nodeX = x + node.x();
        int nodeY = y + node.y();
        boolean found = view.found().contains(node.id());
        List<Component> tip = found ? List.of(BookPages.depositName(node.id())) : List.of(
                BookPages.text("node.observation"),
                BookCanvas.soft(BookPages.text("deposit." + node.id() + ".idea")));
        plate(canvas, nodeX, nodeY, BIG, found, tip, over,
                () -> open.accept(new Place(Kind.DEPOSIT, node.id()), 0));
        if (found) {
            canvas.graphics.renderFakeItem(BookIcons.deposit(node.id()), nodeX - 8, nodeY - 8);
            return;
        }
        canvas.text(Component.literal("?"), nodeX - 2, nodeY - 3,
                view.hinted().contains(node.id()) ? 0xFFE08A : 0xC6D0D3);
        int pages = (int) view.pages().stream().filter(page -> page.deposit().equals(node.id())).count();
        if (pages > 0) {
            canvas.badge(pages, nodeX + BIG, nodeY + BIG - 7);
        }
    }

    private static void entry(BookCanvas canvas, BookView view, Entry entry, int x, int y, boolean over,
            ObjIntConsumer<Place> open) {
        int nodeX = x + entry.x();
        int nodeY = y + entry.y();
        if (!BookPages.known(entry, view)) {
            canvas.rect(nodeX - LOCKED, nodeY - LOCKED, 2 * LOCKED, 2 * LOCKED, 0x151C20);
            canvas.rect(nodeX - LOCKED + 1, nodeY - LOCKED + 1, 2 * LOCKED - 2, 2 * LOCKED - 2, 0x2F3E46);
            if (over) {
                canvas.hit(nodeX - SMALL, nodeY - SMALL, 2 * SMALL, 2 * SMALL,
                        List.of(BookCanvas.soft(BookPages.text("node.locked"))), null);
            }
            return;
        }
        plate(canvas, nodeX, nodeY, SMALL, true, List.of(BookPages.text("entry." + entry.id() + ".name")), over,
                () -> open.accept(new Place(Kind.ENTRY, entry.id()), 0));
        String mined = entry.ores().stream().filter(view.ores()::contains).findFirst().orElseThrow();
        canvas.graphics.renderFakeItem(BookIcons.ore(mined), nodeX - 8, nodeY - 8);
    }

    private static void special(BookCanvas canvas, BookContent content, String node, Kind kind, Component name,
            ItemLike icon, int x, int y, boolean over, ObjIntConsumer<Place> open) {
        @Nullable Spot spot = content.nodes().get(node);
        if (spot != null) {
            plate(canvas, x + spot.x(), y + spot.y(), BIG, true, List.of(name), over,
                    () -> open.accept(new Place(kind, ""), 0));
            canvas.graphics.renderFakeItem(new ItemStack(icon), x + spot.x() - 8, y + spot.y() - 8);
        }
    }

    private static void unknown(BookCanvas canvas, BookView view, BookContent content, int x, int y, boolean over,
            ObjIntConsumer<Place> open) {
        @Nullable Spot spot = content.nodes().get("new");
        if (spot == null) {
            return;
        }
        int pages = (int) view.pages().stream().filter(page -> page.deposit().isEmpty()).count();
        int nodeX = x + spot.x();
        int nodeY = y + spot.y();
        plate(canvas, nodeX, nodeY, BIG, pages > 0, List.of(BookPages.text("node.unknown"),
                BookCanvas.soft(pages > 0 ? BookPages.text("node.unsolved", pages) : BookPages.text("node.solved"))),
                over, () -> open.accept(new Place(Kind.UNKNOWN, ""), 0));
        canvas.graphics.renderFakeItem(new ItemStack(Items.FILLED_MAP), nodeX - 8, nodeY - 8);
        if (pages > 0) {
            canvas.badge(pages, nodeX + BIG, nodeY + BIG - 7);
        } else {
            canvas.veil(nodeX - 8, nodeY - 8, 0xB046555E);
        }
    }

    /**
     * Draws the plate of a node.
     *
     * @param canvas canvas to draw on
     * @param x X of the middle in pixels
     * @param y Y of the middle in pixels
     * @param radius half the width in pixels
     * @param open true for gold on paper, false for grey
     * @param tip lines of the tooltip
     * @param over whether the mouse is over the visible part of the overview
     * @param click what a click does
     */
    private static void plate(BookCanvas canvas, int x, int y, int radius, boolean open, List<Component> tip,
            boolean over, Runnable click) {
        boolean hover = over && canvas.hit(x - radius, y - radius, 2 * radius, 2 * radius, tip, click);
        int line = open ? hover ? 0xFFE08A : 0xC08A2E : hover ? 0xB8C4C8 : 0x6D7D85;
        canvas.rect(x - radius + 1, y - radius, 2 * radius - 2, 2 * radius, 0x12181B);
        canvas.rect(x - radius, y - radius + 1, 2 * radius, 2 * radius - 2, 0x12181B);
        canvas.rect(x - radius + 1, y - radius + 1, 2 * radius - 2, 2 * radius - 2, line);
        canvas.rect(x - radius + 2, y - radius + 2, 2 * radius - 4, 2 * radius - 4, open ? 0xEFE1BB : 0x46555E);
        if (radius == BIG) {
            for (int i = 0; i < 4; i++) {
                canvas.rect(x + (i % 2 * 2 - 1) * (radius - 2) - 1, y + (i / 2 * 2 - 1) * (radius - 2) - 1, 3, 3,
                        open ? 0xF3CF74 : 0x8A99A0);
            }
        }
    }
}
