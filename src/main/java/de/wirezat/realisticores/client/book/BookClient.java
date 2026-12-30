package de.wirezat.realisticores.client.book;

import de.wirezat.realisticores.book.BookPayload;
import de.wirezat.realisticores.book.BookView;
import de.wirezat.realisticores.book.MapVerdictsPayload;
import org.jetbrains.annotations.Nullable;

/** The content of the field book the server last sent. */
public final class BookClient {
    private static @Nullable BookView view;
    private static @Nullable MapVerdictsPayload verdicts;

    private BookClient() {
    }

    /**
     * Keeps the content the server sent.
     *
     * @param payload the content
     */
    public static void receive(BookPayload payload) {
        view = payload.view();
    }

    /**
     * Keeps what the server said about the carried maps.
     *
     * @param payload the verdicts
     */
    public static void receive(MapVerdictsPayload payload) {
        verdicts = payload;
    }
}
