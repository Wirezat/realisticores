package de.wirezat.realisticores.client.book;

import java.util.ArrayList;
import java.util.List;
import java.util.function.ToIntFunction;

/** Breaks text into lines and lines into pages. */
public final class BookLayout {
    private BookLayout() {
    }

    /**
     * Breaks a paragraph after spaces and hyphens, and inside a word only if the word is wider than a line.
     *
     * @param paragraph runs of the paragraph
     * @param width width of a line in pixels
     * @param measure gives the width of a text in pixels
     * @return runs per line
     */
    public static List<List<Run>> wrap(List<Run> paragraph, int width, ToIntFunction<String> measure) {
        List<List<Run>> lines = new ArrayList<>();
        List<Run> line = new ArrayList<>();
        int used = 0;
        for (List<Run> word : words(paragraph)) {
            if (!line.isEmpty() && used + visibleWidth(word, measure) > width) {
                lines.add(line);
                line = new ArrayList<>();
                used = 0;
            }
            for (Run run : word) {
                Run rest = run;
                while (used + measure.applyAsInt(rest.text().stripTrailing()) > width) {
                    int fitting = fitting(rest.text(), width - used, measure);
                    if (fitting == 0 && line.isEmpty()) {
                        fitting = rest.text().offsetByCodePoints(0, 1);
                    }
                    if (fitting > 0) {
                        line.add(rest.part(0, fitting));
                    }
                    lines.add(line);
                    line = new ArrayList<>();
                    used = 0;
                    rest = rest.part(fitting, rest.text().length());
                }
                if (!rest.text().isEmpty()) {
                    line.add(rest);
                    used += measure.applyAsInt(rest.text());
                }
            }
        }
        if (!line.isEmpty()) {
            lines.add(line);
        }
        return lines;
    }

    /**
     * Spreads lines over pages.
     *
     * @param lines the lines
     * @param firstPage lines that fit on the first page
     * @param nextPages lines that fit on every other page
     * @param <L> kind of line
     * @return lines per page
     */
    public static <L> List<List<L>> pages(List<L> lines, int firstPage, int nextPages) {
        List<List<L>> pages = new ArrayList<>();
        int from = 0;
        while (from < lines.size()) {
            int to = Math.min(lines.size(), from + (pages.isEmpty() ? firstPage : nextPages));
            pages.add(lines.subList(from, to));
            from = to;
        }
        return pages;
    }

    /**
     * Splits runs into words, each with the space or hyphen that ends it; a word can span several runs.
     *
     * @param runs the runs
     * @return runs per word
     */
    private static List<List<Run>> words(List<Run> runs) {
        List<List<Run>> words = new ArrayList<>();
        List<Run> word = new ArrayList<>();
        for (Run run : runs) {
            int start = 0;
            for (int i = 0; i < run.text().length(); i++) {
                char c = run.text().charAt(i);
                if (c == ' ' || c == '-') {
                    word.add(run.part(start, i + 1));
                    words.add(word);
                    word = new ArrayList<>();
                    start = i + 1;
                }
            }
            if (start < run.text().length()) {
                word.add(run.part(start, run.text().length()));
            }
        }
        if (!word.isEmpty()) {
            words.add(word);
        }
        return words;
    }

    private static int visibleWidth(List<Run> word, ToIntFunction<String> measure) {
        int width = 0;
        for (int i = 0; i < word.size(); i++) {
            String text = word.get(i).text();
            width += measure.applyAsInt(i == word.size() - 1 ? text.stripTrailing() : text);
        }
        return width;
    }

    /**
     * Counts the characters that fit into a width.
     *
     * @param text the text
     * @param width the width in pixels
     * @param measure gives the width of a text in pixels
     * @return number of characters, never cutting one in half
     */
    private static int fitting(String text, int width, ToIntFunction<String> measure) {
        int end = 0;
        while (end < text.length()) {
            int next = text.offsetByCodePoints(end, 1);
            if (measure.applyAsInt(text.substring(0, next)) > width) {
                break;
            }
            end = next;
        }
        return end;
    }
}
