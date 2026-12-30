package de.wirezat.realisticores.book;

/**
 * The occurrence of a deposit a position belongs to.
 *
 * @param x world X of its centre
 * @param z world Z of its centre
 * @param flagX world X of the part a find flags, for a kimberlite field the pipe
 * @param flagZ world Z of that part
 * @param loose true for deposits spread over an area without a centre; the centre is then the position itself
 */
public record Site(int x, int z, int flagX, int flagZ, boolean loose) {
}
