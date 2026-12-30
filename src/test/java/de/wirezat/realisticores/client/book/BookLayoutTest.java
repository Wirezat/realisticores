package de.wirezat.realisticores.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class BookLayoutTest {
    @Test
    void aWordWiderThanThePageIsSplit() {
        List<List<Run>> lines = BookLayout.wrap(List.of(new Run("Lagerstättenkartenverkäufer", false,
                Optional.empty())), 114,
                text -> text.length() * 6);
        assertEquals(2, lines.size());
    }

    @Test
    void longTextFlowsOntoTheNextPage() {
        assertEquals(List.of(15, 15, 2), BookLayout.pages(Collections.nCopies(32, "x"), 15,
                15).stream().map(List::size).toList());
    }
}
