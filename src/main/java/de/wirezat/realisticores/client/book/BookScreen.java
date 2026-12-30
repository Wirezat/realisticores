package de.wirezat.realisticores.client.book;

import com.mojang.blaze3d.platform.InputConstants;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.book.BookView;
import de.wirezat.realisticores.book.MapVerdictsPayload;
import de.wirezat.realisticores.client.book.Place.Kind;
import java.util.List;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.saveddata.maps.MapId;
import org.jetbrains.annotations.Nullable;

/** The open field book; it keeps its place while it is closed. */
final class BookScreen extends Screen {
    private static final ResourceLocation SPREAD =
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "textures/gui/book/spread.png");
    private static final int WIDTH = 330;
    private static final int HEIGHT = 200;
    private static final int BOOK_X = 8;
    private static final int BOOK_Y = 10;
    private static final int BOOK_WIDTH = 280;
    private static final int BOOK_HEIGHT = 180;
    private static final int COVER = 6;
    private static final int TEXT_Y = 14;
    private static final int LEFT_TEXT = 17;
    private static final int RIGHT_TEXT = 149;
    private static final int ARROW_Y = 157;
    private static final int ARROW_WIDTH = 23;
    private static final int ARROW_HEIGHT = 13;
    private static final int WHEEL_STEP = 24;
    private static final int DRAG_START = 3;
    private static final int ABOVE_PAGE = 400;

    private final NetView net = new NetView();
    private Place place = Place.NET;
    private int spread;
    private BookView view;
    private List<Side> sides = List.of();
    private @Nullable PastePopup popup;
    private @Nullable MapId awaited;
    private @Nullable BookCanvas canvas;
    private boolean pressed;
    private double dragged;

    /**
     * Creates the screen.
     *
     * @param view what the player knows
     */
    BookScreen(BookView view) {
        super(ModItems.FIELD_BOOK.get().getDescription());
        this.view = view;
    }

    /**
     * Shows new content; after gluing a map the page with that map is opened.
     *
     * @param view what the player knows now
     */
    void show(BookView view) {
        this.view = view;
        if (font == null) {
            return;
        }
        layOut();
        if (awaited != null) {
            view.pages().stream().filter(page -> page.map().filter(map -> map.id().equals(awaited)).isPresent())
                    .findFirst().ifPresent(page -> open(page.deposit().isEmpty() ? new Place(Kind.UNKNOWN, "")
                            : new Place(Kind.DEPOSIT, page.deposit()), page.number()));
            awaited = null;
        }
    }

    /**
     * Passes on what the server said about the carried maps.
     *
     * @param payload the answer
     */
    void judged(MapVerdictsPayload payload) {
        if (popup != null) {
            popup.judged(payload);
        }
    }

    @Override
    public void added() {
        super.added();
        popup = null;
        pressed = false;
    }

    @Override
    protected void init() {
        layOut();
    }

    private void layOut() {
        sides = place.kind() == Kind.NET ? List.of() : BookPages.of(place, view, font, this::open);
        spread = Math.clamp(spread, 0, Math.max(0, sides.size() / 2 - 1));
    }

    /**
     * Opens a chapter.
     *
     * @param target the chapter
     * @param anchor number of the occurrence or guide chapter to open, 0 for the start
     */
    private void open(Place target, int anchor) {
        place = target;
        spread = 0;
        layOut();
        for (int i = 0; anchor > 0 && i < sides.size(); i++) {
            if (sides.get(i).anchor() == anchor) {
                spread = i / 2;
                break;
            }
        }
        rustle();
    }

    private void rustle() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }

    private void turn(int spreads) {
        int target = Math.clamp(spread + spreads, 0, Math.max(0, sides.size() / 2 - 1));
        if (popup == null && target != spread) {
            spread = target;
            rustle();
        }
    }

    /**
     * Finds the occurrence whose sides are open.
     *
     * @return its number, 0 if there is none
     */
    private int openPage() {
        if (place.kind() != Kind.DEPOSIT && place.kind() != Kind.UNKNOWN) {
            return 0;
        }
        for (int i = Math.min(2 * spread, sides.size() - 1); i >= 0; i--) {
            if (sides.get(i).anchor() > 0) {
                return sides.get(i).anchor();
            }
        }
        return 0;
    }

    private int bookX() {
        return (width - WIDTH) / 2 + BOOK_X;
    }

    private int bookY() {
        return (height - HEIGHT) / 2 + BOOK_Y;
    }

    private boolean overNet(double mouseX, double mouseY) {
        double x = mouseX - bookX() - COVER;
        double y = mouseY - bookY() - COVER;
        return place.kind() == Kind.NET && popup == null && x >= 0 && x < NetView.WIDTH && y >= 0
                && y < NetView.HEIGHT;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        if (popup != null) {
            popup = null;
        } else if (place.kind() != Kind.NET) {
            open(Place.NET, 0);
        } else {
            super.onClose();
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        int step = switch (key) {
            case InputConstants.KEY_LEFT, InputConstants.KEY_PAGEUP -> -1;
            case InputConstants.KEY_RIGHT, InputConstants.KEY_PAGEDOWN -> 1;
            default -> 0;
        };
        if (step == 0) {
            return super.keyPressed(key, scanCode, modifiers);
        }
        turn(step);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = -(int) Math.signum(scrollY);
        if (place.kind() == Kind.NET && popup == null) {
            net.scroll(0, step * WHEEL_STEP);
        } else {
            turn(step);
        }
        return true;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        pressed = button == InputConstants.MOUSE_BUTTON_LEFT;
        dragged = 0;
        return pressed || super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (pressed && (dragged > 0 || overNet(mouseX, mouseY))) {
            dragged += Math.hypot(dragX, dragY);
            net.scroll(-dragX, -dragY);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (pressed && button == InputConstants.MOUSE_BUTTON_LEFT) {
            pressed = false;
            if (dragged <= DRAG_START && canvas != null) {
                canvas.at(mouseX, mouseY).map(BookCanvas.Hit::click).ifPresent(Runnable::run);
            }
        }
        return true;
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        canvas = new BookCanvas(graphics, font, mouseX, mouseY);
        int x = bookX();
        int y = bookY();
        bookmarks(x + BOOK_WIDTH - 2, y);
        graphics.blit(SPREAD, x, y, 0, 0, BOOK_WIDTH, BOOK_HEIGHT, BOOK_WIDTH, BOOK_HEIGHT);
        if (place.kind() == Kind.NET) {
            net.draw(canvas, view, x + COVER, y + COVER, overNet(mouseX, mouseY), this::open);
        } else {
            sides.get(2 * spread).drawer().draw(canvas, x + LEFT_TEXT, y + TEXT_Y);
            sides.get(2 * spread + 1).drawer().draw(canvas, x + RIGHT_TEXT, y + TEXT_Y);
            arrows(x, y);
        }
        graphics.pose().pushPose();
        if (popup != null) {
            graphics.pose().translate(0, 0, ABOVE_PAGE);
            popup.draw(canvas, x + 69, y + 36);
        }
        canvas.tooltip();
        graphics.pose().popPose();
    }

    private void bookmarks(int x, int y) {
        boolean notes = place.kind() != Kind.GRAINS && place.kind() != Kind.GUIDE;
        bookmark(x, y + 14, Items.IRON_PICKAXE, notes, "tab.deposits", () -> open(Place.NET, 0));
        bookmark(x, y + 37, ModItems.IRON_PAN, place.kind() == Kind.GRAINS, "tab.grains",
                () -> open(new Place(Kind.GRAINS, ""), 0));
        bookmark(x, y + 60, Items.WRITABLE_BOOK, place.kind() == Kind.GUIDE, "tab.guide",
                () -> open(new Place(Kind.GUIDE, ""), 0));
        if (notes) {
            bookmark(x, y + 146, Items.FILLED_MAP, false, "map.paste",
                    () -> popup = new PastePopup(openPage(), () -> popup = null, map -> awaited = map));
        }
    }

    private void bookmark(int x, int y, ItemLike icon, boolean active, String name, Runnable click) {
        int length = active ? 26 : 22;
        Component tip = BookPages.text(name);
        canvas.rect(x, y, length, 20, 0x151A1D);
        canvas.rect(x, y + 1, length - 1, 18, 0x46555E);
        canvas.rect(x, y + 2, length - 2, 16, active ? 0xF9EED0 : 0xD1BFA1);
        canvas.graphics.renderFakeItem(icon.asItem().getDefaultInstance(), x + (active ? 6 : 3), y + 2);
        canvas.hit(x, y, length, 20, List.of(tip), click);
    }

    private void arrows(int x, int y) {
        int spreads = sides.size() / 2;
        if (spread > 0) {
            arrow("page_backward", x + 18, y + ARROW_Y, -1);
        }
        if (spread + 1 < spreads) {
            arrow("page_forward", x + 232, y + ARROW_Y, 1);
        }
        if (spreads > 1) {
            Component number = Component.literal(spread + 1 + "/" + spreads);
            canvas.text(number, x + 206 - font.width(number) / 2, y + 160, BookCanvas.SOFT);
        }
    }

    private void arrow(String sprite, int x, int y, int step) {
        boolean over = canvas.hit(x, y, ARROW_WIDTH, ARROW_HEIGHT, List.of(), () -> turn(step));
        canvas.graphics.blitSprite(ResourceLocation.withDefaultNamespace(
                "widget/" + sprite + (over ? "_highlighted" : "")), x, y, ARROW_WIDTH, ARROW_HEIGHT);
    }
}
