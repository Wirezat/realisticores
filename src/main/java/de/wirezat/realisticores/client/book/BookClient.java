package de.wirezat.realisticores.client.book;

import de.wirezat.realisticores.book.BookPayload;
import de.wirezat.realisticores.book.MapVerdictsPayload;
import net.minecraft.client.Minecraft;
import org.jetbrains.annotations.Nullable;

/** Takes what the server says about the field book and keeps the book until the player leaves the world. */
public final class BookClient {
    private static @Nullable BookScreen screen;

    private BookClient() {
    }

    /**
     * Shows the content the server sent; a closed book is only opened if the server says so.
     *
     * @param payload the content
     */
    public static void receive(BookPayload payload) {
        if (screen == null) {
            screen = new BookScreen(payload.view());
        } else {
            screen.show(payload.view());
        }
        if (payload.open()) {
            Minecraft.getInstance().setScreen(screen);
        }
    }

    /**
     * Passes on what the server said about the carried maps.
     *
     * @param payload the verdicts
     */
    public static void receive(MapVerdictsPayload payload) {
        if (screen != null) {
            screen.judged(payload);
        }
    }

    /** Forgets the book of the world the player left. */
    public static void forget() {
        screen = null;
    }
}
