package de.wirezat.realisticores.client.book;

/**
 * Where a linked word leads.
 *
 * @param kind {@code e} for an entry, {@code d} for a deposit, {@code g} for a chapter of the guide
 * @param target id of the entry or deposit, or number of the chapter
 */
public record Link(char kind, String target) {
}
