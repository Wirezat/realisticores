package de.wirezat.realisticores.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;

class BookTextTest {
    private static final String TEXT =
            "Im Hang steckt [Zinn](e:cassiterite). Daneben [Topas](e:gems) und [Lapis](e:lapis). *Schön.*";

    @Test
    void sentencesVanishWithTheirOre() {
        assertEquals("Daneben Topas und Lapis. Schön.", plain(BookText.parse(TEXT,
                link -> !link.target().equals("cassiterite"))));
    }

    @Test
    void aSentenceKeepsPlainTextWhileOneLinkIsVisible() {
        List<List<Run>> parsed = BookText.parse(TEXT, link -> !link.target().equals("lapis"));
        assertEquals("Im Hang steckt Zinn. Daneben Topas und Lapis. Schön.", plain(parsed));
        assertEquals(List.of("Zinn", "Topas"), linked(parsed));
        assertTrue(parsed.getFirst().getLast().italic());
    }

    @Test
    void aTextNeverVanishesAsAWhole() {
        assertEquals("Nur Zinn.", plain(BookText.parse("Nur [Zinn](e:cassiterite).", link -> false)));
    }

    private static String plain(List<List<Run>> paragraphs) {
        return paragraphs.stream().map(runs -> runs.stream().map(Run::text).collect(Collectors.joining()))
                .collect(Collectors.joining("|"));
    }

    private static List<String> linked(List<List<Run>> paragraphs) {
        return paragraphs.stream().flatMap(List::stream).filter(run -> run.link().isPresent()).map(Run::text).toList();
    }
}
