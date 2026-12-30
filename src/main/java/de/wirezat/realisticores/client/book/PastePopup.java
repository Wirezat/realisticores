package de.wirezat.realisticores.client.book;

import de.wirezat.realisticores.book.JudgeMapsPayload;
import de.wirezat.realisticores.book.MapPasting.Verdict;
import de.wirezat.realisticores.book.MapVerdictsPayload;
import de.wirezat.realisticores.book.PasteMapPayload;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jetbrains.annotations.Nullable;

/** The window that offers the carried maps for gluing. */
final class PastePopup {
    static final int WIDTH = 142;

    private static final int LEAST_HEIGHT = 94;
    private static final int COLUMNS = 7;
    private static final int PADDING = 8;
    private static final int GRID_TOP = 20;
    private static final int SLOT = BookCanvas.SLOT;
    private static final int TEXT = 0x404040;
    private static final Set<Verdict> ACCEPTED = EnumSet.of(Verdict.PASTE, Verdict.REPLACE, Verdict.FINDS_PAGE);

    private final int page;
    private final Runnable close;
    private final Consumer<MapId> pasted;
    private Map<Integer, Verdict> verdicts = Map.of();

    /**
     * Opens the window and asks the server about the carried maps.
     *
     * @param page number of the open page, 0 without one
     * @param close closes the window
     * @param pasted told which map is being glued
     */
    PastePopup(int page, Runnable close, Consumer<MapId> pasted) {
        this.page = page;
        this.close = close;
        this.pasted = pasted;
        PacketDistributor.sendToServer(new JudgeMapsPayload(page));
    }

    /**
     * Takes the answer of the server.
     *
     * @param payload the answer; one for another page is dropped
     */
    void judged(MapVerdictsPayload payload) {
        if (payload.page() == page) {
            verdicts = payload.verdicts();
        }
    }

    /**
     * Draws the window over the screen.
     *
     * @param canvas canvas to draw on
     * @param x left edge in pixels
     * @param y top edge in pixels
     */
    void draw(BookCanvas canvas, int x, int y) {
        Inventory inventory = Minecraft.getInstance().player.getInventory();
        List<Integer> slots = IntStream.range(0, inventory.getContainerSize())
                .filter(slot -> inventory.getItem(slot).is(Items.FILLED_MAP)).boxed().toList();
        int height = Math.max(LEAST_HEIGHT, GRID_TOP + Math.ceilDiv(slots.size(), COLUMNS) * SLOT + PADDING);
        canvas.coverHits();
        canvas.graphics.fill(0, 0, canvas.graphics.guiWidth(), canvas.graphics.guiHeight(), 0xB3101010);
        canvas.add(new BookCanvas.Hit(0, 0, canvas.graphics.guiWidth(), canvas.graphics.guiHeight(), List.of(), close,
                true));
        canvas.add(new BookCanvas.Hit(x, y, WIDTH, height, List.of(), null, true));
        canvas.rect(x, y, WIDTH, height, 0x000000);
        canvas.rect(x + 1, y + 1, WIDTH - 2, height - 2, 0xFFFFFF);
        canvas.rect(x + 3, y + 3, WIDTH - 4, height - 4, 0x555555);
        canvas.rect(x + 3, y + 3, WIDTH - 6, height - 6, 0xC6C6C6);
        canvas.text(BookPages.text("map.paste"), x + PADDING, y + 7, TEXT);
        if (slots.isEmpty()) {
            canvas.graphics.drawWordWrap(canvas.font, BookPages.text("map.none"), x + PADDING, y + GRID_TOP,
                    WIDTH - 2 * PADDING, 0xFF000000 | TEXT);
        }
        for (int i = 0; i < slots.size(); i++) {
            cell(canvas, slots.get(i), inventory.getItem(slots.get(i)), x + PADDING + i % COLUMNS * SLOT,
                    y + GRID_TOP + i / COLUMNS * SLOT);
        }
    }

    private void cell(BookCanvas canvas, int slot, ItemStack map, int x, int y) {
        canvas.rect(x, y, SLOT, SLOT, 0xFFFFFF);
        canvas.rect(x, y, SLOT - 1, SLOT - 1, 0x373737);
        canvas.rect(x + 1, y + 1, SLOT - 2, SLOT - 2, 0x8B8B8B);
        canvas.graphics.renderFakeItem(map, x + 1, y + 1);
        @Nullable MapItemSavedData data = MapItem.getSavedData(map, Minecraft.getInstance().level);
        List<Component> tip = new ArrayList<>(List.of(map.getHoverName()));
        if (data != null) {
            int span = 128 << data.scale;
            tip.add(BookCanvas.soft(BookPages.text("map.zoom", data.scale, span, span)));
            canvas.badge(data.scale, x + SLOT - 1, y + 9);
        }
        @Nullable Verdict verdict = verdicts.get(slot);
        if (verdict != null) {
            tip.add(BookCanvas.soft(explain(verdict)));
        }
        boolean accepted = verdict == null || ACCEPTED.contains(verdict);
        if (!accepted) {
            canvas.veil(x + 1, y + 1, 0xA68B8B8B);
        }
        if (canvas.hit(x, y, SLOT, SLOT, tip, accepted ? () -> paste(slot, map) : null)) {
            canvas.veil(x + 1, y + 1, 0x80FFFFFF);
        }
    }

    private void paste(int slot, ItemStack map) {
        pasted.accept(map.get(DataComponents.MAP_ID));
        PacketDistributor.sendToServer(new PasteMapPayload(slot, page));
        close.run();
    }

    private Component explain(Verdict verdict) {
        return switch (verdict) {
            case PASTE -> BookPages.text("map.on_place", page);
            case REPLACE -> BookPages.text("map.replaces");
            case FINDS_PAGE -> BookPages.text("map.finds_page");
            case OPEN_PLACE -> BookPages.text("map.open_place");
            case HAS_SURVEY -> BookPages.text("map.has_survey");
            case NOT_COVERED -> BookPages.text("map.not_covered", page);
            case NOT_OVERWORLD -> BookPages.text("map.not_overworld");
        };
    }
}
