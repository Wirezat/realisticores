package de.wirezat.realisticores.client.book;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.book.BookView;
import de.wirezat.realisticores.book.BookView.PageView;
import de.wirezat.realisticores.book.Wash;
import de.wirezat.realisticores.client.PanScreen;
import de.wirezat.realisticores.client.book.BookContent.Amount;
import de.wirezat.realisticores.client.book.BookContent.DepositNode;
import de.wirezat.realisticores.client.book.BookContent.Entry;
import de.wirezat.realisticores.client.book.BookContent.Picture;
import de.wirezat.realisticores.client.book.Place.Kind;
import de.wirezat.realisticores.client.book.Side.Drawer;
import de.wirezat.realisticores.forge.Forging;
import de.wirezat.realisticores.indicator.Indicators;
import de.wirezat.realisticores.kimberlite.KimberlitePipe;
import de.wirezat.realisticores.ley.LeyLineDeposit;
import de.wirezat.realisticores.ore.Indicator;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.ObjIntConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Lays out the sides of one chapter from the texts and the notes of the player. */
final class BookPages {
    private static final String KEY = "book.realisticores.";
    private static final int WIDTH = BookCanvas.TEXT_WIDTH;
    private static final int LINE = BookCanvas.LINE;
    private static final int SLOT = BookCanvas.SLOT;
    private static final int PARAGRAPH_GAP = 4;
    private static final int LAST_LINE = 134;
    private static final int SPREAD_BOTTOM = 152;
    private static final int BOTTOM = 143;
    private static final int PICTURE_HEIGHT = 57;
    private static final int RECIPE_HEIGHT = 32;
    private static final int ROW = 16;
    private static final int WASH_ROWS = 8;
    private static final int SLOTS_PER_ROW = 6;
    private static final int LINK_COLOR = 0x2A6480;
    private static final int LOCKED_LINK_COLOR = 0x6F7F80;
    private static final int ITALIC_COLOR = 0x6B5130;
    private static final Drawer NOTHING = (canvas, x, y) -> {
    };

    private final BookContent content = BookContent.current();
    private final BookView view;
    private final Font font;
    private final int bottom;
    private final ObjIntConsumer<Place> open;
    private final List<Side> sides = new ArrayList<>();
    private @Nullable BlockPos lit;

    /**
     * A line of text.
     *
     * @param runs its runs
     * @param last whether it ends a paragraph
     */
    private record Line(List<Run> runs, boolean last) {
    }

    private BookPages(BookView view, Font font, int bottom, ObjIntConsumer<Place> open) {
        this.view = view;
        this.font = font;
        this.bottom = bottom;
        this.open = open;
    }

    /**
     * Lays out a chapter.
     *
     * @param place the chapter, not the overview
     * @param view what the player knows
     * @param font the font
     * @param open opens a chapter at an anchor, 0 for its start
     * @return its sides, always an even number
     */
    static List<Side> of(Place place, BookView view, Font font, ObjIntConsumer<Place> open) {
        List<Side> spread = new BookPages(view, font, SPREAD_BOTTOM, open).build(place);
        return spread.size() <= 2 ? spread : new BookPages(view, font, BOTTOM, open).build(place);
    }

    /**
     * Tells whether an entry belongs into the book of this world.
     *
     * @param entry the entry
     * @param view what the player knows
     * @return true if one of its ores can be found
     */
    static boolean shown(Entry entry, BookView view) {
        return entry.ores().stream().anyMatch(view.visibility()::ore);
    }

    /**
     * Tells whether the player may read an entry.
     *
     * @param entry the entry
     * @param view what the player knows
     * @return true if they mined one of its ores
     */
    static boolean known(Entry entry, BookView view) {
        return entry.ores().stream().anyMatch(view.ores()::contains);
    }

    /**
     * Names a deposit.
     *
     * @param deposit deposit id
     * @return its name
     */
    static Component depositName(String deposit) {
        return Component.translatable("jei.realisticores.deposit." + deposit + ".name");
    }

    static MutableComponent text(String key, Object... values) {
        return Component.translatable(KEY + key, values);
    }

    private List<Side> build(Place place) {
        switch (place.kind()) {
            case INTRO -> {
                write(0, text("intro.0.title"), 0, NOTHING, "intro.0");
                write(0, text("intro.1.title"), 0, NOTHING, "intro.1");
            }
            case HISTORY -> {
                write(0, text("history.0.title"), 0, NOTHING, "history.0");
                add(0, this::questions);
            }
            case UNKNOWN -> {
                if (pages("").isEmpty()) {
                    write(0, text("unknown.title"), 0, NOTHING, "unknown.empty");
                }
                pages("").forEach(this::occurrence);
            }
            case DEPOSIT -> deposit(place.target());
            case ENTRY -> content.entries().stream().filter(entry -> entry.id().equals(place.target()))
                    .forEach(this::entry);
            case GRAINS -> {
                add(0, this::grains);
                grain(place.target());
            }
            case GUIDE -> guide();
            default -> {
            }
        }
        even();
        return sides;
    }

    private List<PageView> pages(String deposit) {
        return view.pages().stream().filter(page -> page.deposit().equals(deposit)).toList();
    }

    private void add(int anchor, Drawer drawer) {
        sides.add(new Side(anchor, drawer));
    }

    private void even() {
        if (sides.size() % 2 == 1) {
            sides.add(Side.BLANK);
        }
    }

    /**
     * Adds a text; what does not fit goes on to further sides.
     *
     * @param anchor anchor of the first side
     * @param title heading, null for none
     * @param height height of the drawing between heading and text in pixels
     * @param above the drawing between heading and text
     * @param key key of the text without prefix
     */
    private void write(int anchor, @Nullable Component title, int height, Drawer above, String key) {
        write(anchor, title, height, above, key, bottom);
    }

    private void write(int anchor, @Nullable Component title, int height, Drawer above, String key, int firstBottom) {
        List<Line> lines = lines(key);
        int gaps = (int) lines.stream().filter(Line::last).count() - 1;
        int below = title == null ? 0 : BookCanvas.titleHeight(title, font) + PARAGRAPH_GAP;
        List<List<Line>> parts = BookLayout.pages(lines, Math.max(0, fitting(firstBottom - below - height, gaps)),
                Math.max(1, fitting(bottom, gaps)));
        for (int i = 0; i < parts.size(); i++) {
            List<Line> part = parts.get(i);
            if (i > 0) {
                add(0, (canvas, x, y) -> draw(canvas, part, x, y));
                continue;
            }
            add(anchor, (canvas, x, y) -> {
                if (title != null) {
                    canvas.head(title, x, y);
                }
                above.draw(canvas, x, y + below);
                draw(canvas, part, x, y + below + height);
            });
        }
    }

    private static int fitting(int space, int gaps) {
        return (space - gaps * PARAGRAPH_GAP + 1) / LINE;
    }

    /**
     * Breaks a text into lines, without the sentences about things this world does not have.
     *
     * @param key key of the text without prefix
     * @return its lines
     */
    private List<Line> lines(String key) {
        List<Line> lines = new ArrayList<>();
        for (List<Run> paragraph : BookText.parse(I18n.get(KEY + key), this::shown)) {
            List<List<Run>> wrapped = BookLayout.wrap(paragraph, WIDTH, font::width);
            for (int i = 0; i < wrapped.size(); i++) {
                lines.add(new Line(wrapped.get(i), i == wrapped.size() - 1));
            }
        }
        return lines;
    }

    private boolean shown(Link link) {
        return switch (link.kind()) {
            case 'e' -> content.entries().stream()
                    .anyMatch(entry -> entry.id().equals(link.target()) && shown(entry, view));
            case 'd' -> view.visibility().deposits().contains(link.target());
            default -> true;
        };
    }

    private boolean known(Link link) {
        return switch (link.kind()) {
            case 'e' -> content.entries().stream()
                    .anyMatch(entry -> entry.id().equals(link.target()) && known(entry, view));
            case 'd' -> view.found().contains(link.target());
            default -> true;
        };
    }

    private void follow(Link link) {
        switch (link.kind()) {
            case 'e' -> open.accept(new Place(Kind.ENTRY, link.target()), 0);
            case 'd' -> open.accept(new Place(Kind.DEPOSIT, link.target()), 0);
            default -> open.accept(new Place(Kind.GUIDE, ""), Integer.parseInt(link.target()) + 1);
        }
    }

    private void draw(BookCanvas canvas, List<Line> lines, int x, int y) {
        int lineY = y;
        for (Line line : lines) {
            int runX = x;
            for (Run run : line.runs()) {
                int width = font.width(run.text());
                int color = run.italic() ? ITALIC_COLOR : BookCanvas.INK;
                if (run.link().isPresent()) {
                    Link link = run.link().get();
                    boolean known = known(link);
                    boolean over = canvas.hit(runX, lineY - 1, width, LINE + 1,
                            known ? List.of() : List.of(BookCanvas.soft(text("node.locked"))),
                            known ? () -> follow(link) : null);
                    color = !known ? LOCKED_LINK_COLOR : over ? BookCanvas.LINK_HOVER : LINK_COLOR;
                }
                Component text = Component.literal(run.text());
                canvas.text(run.italic() ? text.copy().withStyle(ChatFormatting.ITALIC) : text, runX, lineY, color);
                runX += width;
            }
            lineY += line.last() ? LINE + PARAGRAPH_GAP : LINE;
        }
    }

    private void deposit(String id) {
        List<PageView> mine = pages(id);
        int end = mine.isEmpty() ? bottom : LAST_LINE - 1;
        String key = "deposit." + id + ".";
        Drawer foot = (canvas, x, y) -> {
            if (!mine.isEmpty()) {
                canvas.link(text("place.mine", mine.size()), x, y,
                        () -> open.accept(new Place(Kind.DEPOSIT, id), mine.getFirst().number()));
            }
        };
        if (view.found().contains(id)) {
            Component name = depositName(id);
            int below = BookCanvas.titleHeight(name, font) + PARAGRAPH_GAP;
            write(0, name, PICTURE_HEIGHT + PARAGRAPH_GAP, (canvas, x, y) -> {
                canvas.graphics.blit(ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID,
                        "textures/gui/deposit/" + id + ".png"), x, y - 1, WIDTH, PICTURE_HEIGHT, 0, 0, 320, 160, 320,
                        160);
                foot.draw(canvas, x, y - below + LAST_LINE);
            }, key + "story", end);
            write(0, text("origin.title"), 0, NOTHING, key + "origin");
            write(0, text(key + "reading.title"), 0, NOTHING, key + "reading");
            add(0, (canvas, x, y) -> finds(canvas, id, x, y));
        } else {
            write(0, text(key + "idea"), 0, NOTHING, key + "hint");
            boolean always = content.deposits().stream().anyMatch(node -> node.id().equals(id) && node.always());
            Component title = text("hint2.title");
            int below = BookCanvas.titleHeight(title, font) + PARAGRAPH_GAP;
            write(0, title, 0, (canvas, x, y) -> foot.draw(canvas, x, y - below + LAST_LINE),
                    always || view.hinted().contains(id) ? key + "hint2" : "hint2.locked", end);
        }
        even();
        mine.forEach(this::occurrence);
    }

    private void finds(BookCanvas canvas, String id, int x, int y) {
        Set<String> placed = view.visibility().ores().getOrDefault(id, Set.of());
        List<String> ores = OreConfig.registry().deposits().get(id).minerals().stream().map(mineral -> mineral.ore())
                .distinct().filter(placed::contains).toList();
        int below = canvas.head(text("finds.title"), x, y) + 3;
        for (int i = 0; i < ores.size(); i++) {
            ore(canvas, ores.get(i), x + 3 + i % SLOTS_PER_ROW * SLOT, below + i / SLOTS_PER_ROW * SLOT, true);
        }
        below += Math.ceilDiv(ores.size(), SLOTS_PER_ROW) * SLOT + 5;
        Set<String> shed = view.visibility().grains().getOrDefault(id, Set.of());
        if (shed.isEmpty()) {
            draw(canvas, lines("finds.no_grains"), x, below);
            return;
        }
        canvas.text(text("finds.grains"), x, below, BookCanvas.SOFT);
        below += LINE + 1;
        for (Indicator indicator : OreConfig.registry().deposits().get(id).indicators()) {
            if (shed.contains(indicator.id())) {
                grainRow(canvas, id, indicator.id(), x, below);
                below += ROW;
            }
        }
    }

    private void grainRow(BookCanvas canvas, String deposit, String grain, int x, int y) {
        ItemStack stack = BookIcons.grain(grain);
        int reach = BookIcons.reach(deposit, grain);
        Component length = Component.literal(reach + " m");
        if (canvas.hit(x - 2, y, WIDTH + 4, ROW, List.of(stack.getHoverName(),
                BookCanvas.soft(text("grain.travel", reach))),
                () -> open.accept(new Place(Kind.GRAINS, grain), 0))) {
            canvas.rect(x - 2, y, WIDTH + 4, ROW, BookCanvas.HOVER);
        }
        canvas.graphics.renderFakeItem(stack, x, y);
        int right = x + WIDTH - font.width(length);
        canvas.text(Component.literal(font.plainSubstrByWidth(stack.getHoverName().getString(), right - x - 22)),
                x + 20, y + 4, 0x000000);
        canvas.text(length, right, y + 4, BookCanvas.SOFT);
    }

    /**
     * Draws the slot of an ore; a click opens its entry or its recipes.
     *
     * @param canvas canvas to draw on
     * @param ore ore id
     * @param x left edge in pixels
     * @param y top edge in pixels
     * @param toEntry true to open the entry, false to open the recipes
     */
    private void ore(BookCanvas canvas, String ore, int x, int y, boolean toEntry) {
        ItemStack stack = BookIcons.ore(ore);
        if (!view.ores().contains(ore)) {
            canvas.slot(stack, x, y, false, List.of(BookCanvas.soft(text("node.locked"))), null);
            return;
        }
        List<Component> tip = new ArrayList<>(List.of(stack.getHoverName()));
        if (!toEntry && RecipeLookup.available()) {
            tip.add(BookCanvas.soft(text("ore.recipes")));
        }
        Runnable entry = content.entries().stream().filter(candidate -> candidate.ores().contains(ore)).findFirst()
                .<Runnable>map(found -> () -> open.accept(new Place(Kind.ENTRY, found.id()), 0)).orElse(null);
        canvas.slot(stack, x, y, true, tip, toEntry ? entry : () -> RecipeLookup.show(stack));
    }

    private void entry(Entry entry) {
        String key = "entry." + entry.id() + ".";
        List<String> ores = entry.ores().stream().filter(view.visibility()::ore).toList();
        write(0, text(key + "name"), SLOT + 4, (canvas, x, y) -> {
            int left = x + (WIDTH - ores.size() * (SLOT + 2) + 2) / 2;
            for (int i = 0; i < ores.size(); i++) {
                ore(canvas, ores.get(i), left + i * (SLOT + 2), y - 1, false);
            }
        }, key + "text");
        List<Picture> pictures = entry.pictures().stream().filter(BookPages::exists).toList();
        write(0, text(key + "use.title"), pictures.size() * RECIPE_HEIGHT, (canvas, x, y) -> {
            for (int i = 0; i < pictures.size(); i++) {
                recipe(canvas, pictures.get(i), x, y + i * RECIPE_HEIGHT);
            }
        }, key + "use");
    }

    /**
     * Tells whether a drawn recipe works in this world.
     *
     * @param picture the recipe
     * @return true if the server knows it, or for forging if the item can be forged
     */
    private static boolean exists(Picture picture) {
        Minecraft minecraft = Minecraft.getInstance();
        return picture.recipe().map(id -> minecraft.level != null
                && minecraft.level.getRecipeManager().byKey(id).isPresent())
                .orElseGet(() -> Forging.all().containsKey(BuiltInRegistries.ITEM.get(picture.input().item())));
    }

    private void recipe(BookCanvas canvas, Picture picture, int x, int y) {
        int slotX = x + (WIDTH - (picture.extra().isPresent() ? 84 : 56)) / 2;
        amount(canvas, picture.input(), slotX, y);
        slotX += SLOT;
        if (picture.extra().isPresent()) {
            canvas.text(Component.literal("+"), slotX + 3, y + 5, BookCanvas.SOFT);
            amount(canvas, picture.extra().get(), slotX + 10, y);
            slotX += 28;
        }
        canvas.rect(slotX + 4, y + 8, 9, 2, BookCanvas.SOFT);
        canvas.rect(slotX + 10, y + 6, 1, 6, BookCanvas.SOFT);
        canvas.rect(slotX + 11, y + 7, 1, 4, BookCanvas.SOFT);
        canvas.rect(slotX + 12, y + 8, 2, 2, BookCanvas.SOFT);
        amount(canvas, picture.output(), slotX + 20, y);
        canvas.centered(BuiltInRegistries.ITEM.get(picture.station()).getDescription(), x, y + 20, BookCanvas.SOFT);
    }

    private static void amount(BookCanvas canvas, Amount amount, int x, int y) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(amount.item()), amount.count());
        canvas.slot(stack, x, y, true, List.of(stack.getHoverName()), null);
    }

    private void grains(BookCanvas canvas, int x, int y) {
        List<String> shown = Indicators.all().stream().map(Indicator::id).filter(grain -> view.grains().contains(grain)
                || view.visibility().grains().values().stream().anyMatch(shed -> shed.contains(grain))).toList();
        int below = canvas.head(text("tab.grains"), x, y) + 3;
        for (int i = 0; i < shown.size(); i++) {
            String grain = shown.get(i);
            boolean known = view.grains().contains(grain);
            ItemStack stack = BookIcons.grain(grain);
            canvas.slot(stack, x + 3 + i % SLOTS_PER_ROW * SLOT, below + i / SLOTS_PER_ROW * SLOT, known,
                    known ? List.of(stack.getHoverName())
                            : List.of(text("unknown.title"), BookCanvas.soft(text("grain.unknown"))),
                    known ? () -> open.accept(new Place(Kind.GRAINS, grain), 0) : null);
        }
        below += Math.ceilDiv(shown.size(), SLOTS_PER_ROW) * SLOT + 6;
        long washed = shown.stream().filter(view.grains()::contains).count();
        canvas.text(text("grain.count", washed, shown.size()), x, below, BookCanvas.SOFT);
    }

    private void grain(String grain) {
        if (!view.grains().contains(grain)) {
            write(0, null, 0, NOTHING, "grain.empty");
            return;
        }
        ItemStack stack = BookIcons.grain(grain);
        List<String> sources = content.deposits().stream().map(DepositNode::id).filter(deposit ->
                view.visibility().grains().getOrDefault(deposit, Set.of()).contains(grain)).toList();
        write(0, stack.getHoverName(), 22 + sources.size() * 21, (canvas, x, y) -> {
            canvas.graphics.renderFakeItem(stack, x + 49, y - 1);
            for (int i = 0; i < sources.size(); i++) {
                String deposit = sources.get(i);
                int row = y + 19 + i * 21;
                canvas.link(view.found().contains(deposit) ? depositName(deposit)
                        : text("deposit." + deposit + ".idea"), x, row,
                        () -> open.accept(new Place(Kind.DEPOSIT, deposit), 0));
                canvas.text(text("grain.reach", BookIcons.reach(deposit, grain)), x, row + 10, BookCanvas.SOFT);
            }
        }, "grain." + grain);
    }

    private void guide() {
        add(0, (canvas, x, y) -> {
            int row = canvas.head(text("tab.guide"), x, y) + 6;
            for (int i = 0; i < content.guidePages().size(); i++) {
                int anchor = i + 1;
                canvas.link(text("guide." + i + ".title"), x, row,
                        () -> open.accept(new Place(Kind.GUIDE, ""), anchor));
                row += 13;
            }
        });
        even();
        for (int chapter = 0; chapter < content.guidePages().size(); chapter++) {
            for (int page = 0; page < content.guidePages().get(chapter); page++) {
                boolean first = page == 0;
                write(first ? chapter + 1 : 0, first ? text("guide." + chapter + ".title") : null, 0, NOTHING,
                        "guide." + chapter + "." + page);
            }
            even();
        }
    }

    private void questions(BookCanvas canvas, int x, int y) {
        int below = canvas.head(text("questions.title"), x, y) + 4;
        for (String deposit : content.questions()) {
            if (!view.visibility().deposits().contains(deposit)) {
                continue;
            }
            boolean solved = view.found().contains(deposit);
            canvas.rect(x, below + 1, 7, 7, BookCanvas.SOFT);
            canvas.rect(x + 1, below + 2, 5, 5, BookCanvas.PAPER);
            if (solved) {
                for (int i = 0; i < 6; i++) {
                    canvas.rect(x + 1 + i, below + (i < 2 ? 4 + i : 7 - i), 1, 2, BookCanvas.GREEN);
                }
            }
            int start = below;
            for (List<Run> line : BookLayout.wrap(BookText.parse(I18n.get(KEY + "question." + deposit), link -> true)
                    .getFirst(), WIDTH - 11, font::width)) {
                canvas.text(Component.literal(line.stream().map(Run::text).reduce("", String::concat)), x + 11, below,
                        solved ? BookCanvas.SOFT : BookCanvas.INK);
                below += LINE;
            }
            if (solved) {
                canvas.hit(x, start, WIDTH, below - start, List.of(depositName(deposit)),
                        () -> open.accept(new Place(Kind.DEPOSIT, deposit), 0));
            }
            below += 2;
        }
    }

    /**
     * Adds the sides of an occurrence: its map, then its washes.
     *
     * @param page the page of the occurrence
     */
    private void occurrence(PageView page) {
        add(page.number(), (canvas, x, y) -> {
            int below = canvas.head(text("place.title", page.number()), x, y);
            canvas.centered(status(page), x, below, page.finds().isEmpty() ? BookCanvas.SOFT : BookCanvas.GREEN);
            BlockPos shown = lit;
            lit = null;
            PlaceSheet.draw(canvas, page, view.blanks(), shown, x, below + 13);
        });
        List<List<Wash>> parts = new ArrayList<>(List.of(new ArrayList<>()));
        int used = 0;
        for (Wash wash : page.washes().reversed()) {
            if (used > 0 && used + rows(wash) > WASH_ROWS) {
                parts.add(new ArrayList<>());
                used = 0;
            }
            parts.getLast().add(wash);
            used += rows(wash);
        }
        parts.forEach(part -> add(0, (canvas, x, y) -> washes(canvas, part, x, y)));
        even();
    }

    private static Component status(PageView page) {
        int finds = page.finds().size();
        if (finds == 0) {
            return text("place.not_found");
        }
        return switch (page.deposit()) {
            case KimberlitePipe.ID -> text(finds == 1 ? "place.pipe" : "place.pipes", finds);
            case LeyLineDeposit.ID -> text(finds == 1 ? "place.line" : "place.lines", finds);
            default -> text("place.found");
        };
    }

    private static int rows(Wash wash) {
        return Math.ceilDiv(wash.grains().tenths().size(), 2);
    }

    private void washes(BookCanvas canvas, List<Wash> washes, int x, int y) {
        int below = canvas.head(text("place.washes"), x, y) + 3;
        if (washes.isEmpty()) {
            draw(canvas, lines("place.no_washes"), x, below);
        }
        for (Wash wash : washes) {
            int height = rows(wash) * ROW;
            if (canvas.hit(x - 2, below, WIDTH + 4, height, PlaceSheet.describe(wash), null)) {
                canvas.rect(x - 2, below, WIDTH + 4, height, BookCanvas.HOVER);
                lit = wash.pos();
            }
            if (wash != washes.getFirst()) {
                canvas.rect(x, below, WIDTH, 1, 0xDCC99D);
            }
            List<String> grains = PlaceSheet.grains(wash);
            for (int i = 0; i < grains.size(); i++) {
                String grain = grains.get(i);
                int left = x + i % 2 * 59;
                int top = below + i / 2 * ROW;
                wash.look().filter(look -> look.indicator().equals(grain)).ifPresentOrElse(
                        look -> canvas.graphics.blitSprite(PanScreen.sprite(look.sprite()), left, top, ROW, ROW),
                        () -> canvas.graphics.renderFakeItem(BookIcons.grain(grain), left, top));
                canvas.text(PanScreen.grams(wash.grains().get(grain)), left + 18, top + 4, 0x000000);
            }
            below += height;
        }
    }
}
