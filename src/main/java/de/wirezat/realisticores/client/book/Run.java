package de.wirezat.realisticores.client.book;

import java.util.Optional;

/**
 * A stretch of text in one style.
 *
 * @param text the text
 * @param italic whether it is slanted
 * @param link where it leads, empty for plain text
 */
public record Run(String text, boolean italic, Optional<Link> link) {
    /**
     * Cuts the run.
     *
     * @param from first character
     * @param to character after the last one
     * @return the cut text in the same style
     */
    Run part(int from, int to) {
        return new Run(text.substring(from, to), italic, link);
    }

    /**
     * Turns the run into plain text.
     *
     * @return the same text without its link
     */
    Run withoutLink() {
        return new Run(text, italic, Optional.empty());
    }
}
