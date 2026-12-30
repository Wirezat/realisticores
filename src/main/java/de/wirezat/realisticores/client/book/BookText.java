package de.wirezat.realisticores.client.book;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Reads the markup of the book: {@code *italic*}, {@code [text](kind:target)} and blank lines between paragraphs. */
public final class BookText {
    private static final Pattern MARKUP = Pattern.compile("\\[([^\\]]+)]\\((\\w):([^)]+)\\)|(\\*)|([^*\\[]+|\\[)");

    private BookText() {
    }

    /**
     * Reads a text and leaves out the sentences whose links all lead to hidden things.
     *
     * @param text the text with markup
     * @param visible tells whether the target of a link is shown
     * @return runs per paragraph; the whole text without links if no sentence is left
     */
    public static List<List<Run>> parse(String text, Predicate<Link> visible) {
        List<List<Run>> paragraphs = new ArrayList<>();
        List<List<Run>> plain = new ArrayList<>();
        for (String paragraph : text.split("\n\n")) {
            List<Run> runs = runs(paragraph);
            plain.add(runs.stream().map(Run::withoutLink).toList());
            List<Run> kept = new ArrayList<>();
            for (List<Run> sentence : sentences(runs)) {
                List<Link> links = sentence.stream().flatMap(run -> run.link().stream()).toList();
                if (links.isEmpty() || links.stream().anyMatch(visible)) {
                    sentence.forEach(run -> kept.add(run.link().filter(visible.negate()).isPresent()
                            ? run.withoutLink() : run));
                }
            }
            if (!kept.isEmpty()) {
                paragraphs.add(trimmed(kept));
            }
        }
        return paragraphs.isEmpty() ? plain : paragraphs;
    }

    /**
     * Splits a paragraph into runs.
     *
     * @param paragraph the paragraph with markup
     * @return its runs
     */
    private static List<Run> runs(String paragraph) {
        List<Run> runs = new ArrayList<>();
        boolean italic = false;
        Matcher matcher = MARKUP.matcher(paragraph);
        while (matcher.find()) {
            if (matcher.group(4) != null) {
                italic = !italic;
            } else if (matcher.group(1) != null) {
                runs.add(new Run(matcher.group(1), italic,
                        Optional.of(new Link(matcher.group(2).charAt(0), matcher.group(3)))));
            } else {
                runs.add(new Run(matcher.group(5), italic, Optional.empty()));
            }
        }
        return runs;
    }

    /**
     * Groups the runs of a paragraph by sentence; the space after a sentence belongs to it.
     *
     * @param runs the runs
     * @return runs per sentence
     */
    private static List<List<Run>> sentences(List<Run> runs) {
        List<List<Run>> sentences = new ArrayList<>();
        List<Run> sentence = new ArrayList<>();
        char last = ' ';
        boolean ended = false;
        for (Run run : runs) {
            int start = 0;
            for (int i = 0; i < run.text().length(); i++) {
                char c = run.text().charAt(i);
                boolean space = Character.isWhitespace(c);
                if (ended && !space) {
                    add(sentence, run, start, i);
                    sentences.add(sentence);
                    sentence = new ArrayList<>();
                    start = i;
                }
                ended = space && (ended || last == '.' || last == '!' || last == '?');
                last = c;
            }
            add(sentence, run, start, run.text().length());
        }
        sentences.add(sentence);
        return sentences;
    }

    private static void add(List<Run> sentence, Run run, int from, int to) {
        if (from < to) {
            sentence.add(run.part(from, to));
        }
    }

    /**
     * Drops the space at the end of a paragraph.
     *
     * @param runs the runs, at least one
     * @return the runs without it
     */
    private static List<Run> trimmed(List<Run> runs) {
        Run last = runs.getLast();
        List<Run> result = new ArrayList<>(runs.subList(0, runs.size() - 1));
        add(result, last, 0, last.text().stripTrailing().length());
        return result;
    }
}
