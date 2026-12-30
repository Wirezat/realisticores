package de.wirezat.realisticores.client.book;

/**
 * A chapter of the book.
 *
 * @param kind kind of chapter
 * @param target id of the deposit, entry or grain, empty where the kind needs none
 */
record Place(Kind kind, String target) {
    static final Place NET = new Place(Kind.NET, "");

    /** Kinds of chapters. */
    enum Kind {
        NET,
        INTRO,
        UNKNOWN,
        HISTORY,
        DEPOSIT,
        ENTRY,
        GRAINS,
        GUIDE
    }
}
