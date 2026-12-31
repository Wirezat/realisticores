package de.wirezat.realisticores.client.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.indicator.Indicators;
import de.wirezat.realisticores.ore.Indicator;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BookContentTest {
    private final BookContent content = BookContent.CODEC
            .parse(JsonOps.INSTANCE, json("/assets/realisticores/book/book.json")).getOrThrow();
    private final Map<String, String> lang = lang("de_de");

    private static JsonObject json(String path) {
        try (Reader reader = new InputStreamReader(BookContentTest.class.getResourceAsStream(path),
                StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static Map<String, String> lang(String language) {
        Map<String, String> texts = new TreeMap<>();
        json("/assets/realisticores/lang/" + language + ".json").entrySet()
                .forEach(entry -> texts.put(entry.getKey(), entry.getValue().getAsString()));
        return texts;
    }

    private static Set<String> bookKeys(String language) {
        return lang(language).keySet().stream().filter(key -> key.startsWith("book.realisticores."))
                .collect(Collectors.toSet());
    }

    private static double longestReach(String grain) {
        return OreConfig.registry().deposits().values().stream().flatMap(deposit -> deposit.indicators().stream())
                .filter(indicator -> indicator.id().equals(grain)).mapToDouble(Indicator::length).max().orElseThrow();
    }

    private List<String> missing(Map<String, String> texts) {
        List<String> keys = new ArrayList<>();
        content.deposits().forEach(deposit -> Stream.of("idea", "hint", "hint2", "story", "origin", "reading.title",
                "reading").forEach(part -> keys.add("deposit." + deposit.id() + "." + part)));
        content.entries().forEach(entry -> Stream.of("name", "text", "use.title", "use")
                .forEach(part -> keys.add("entry." + entry.id() + "." + part)));
        content.questions().forEach(deposit -> keys.add("question." + deposit));
        Indicators.all().forEach(grain -> keys.add("grain." + grain.id()));
        for (int chapter = 0; chapter < content.guidePages().size(); chapter++) {
            keys.add("guide." + chapter + ".title");
            for (int page = 0; page < content.guidePages().get(chapter); page++) {
                keys.add("guide." + chapter + "." + page);
            }
        }
        List<String> missing = new ArrayList<>(keys.stream().map(key -> "book.realisticores." + key)
                .filter(key -> !texts.containsKey(key)).toList());
        texts.entrySet().stream().filter(text -> text.getKey().startsWith("book.realisticores."))
                .flatMap(text -> BookText.parse(text.getValue(), link -> true).stream()).flatMap(List::stream)
                .flatMap(run -> run.link().stream()).filter(link -> !leadsSomewhere(link))
                .forEach(link -> missing.add(link.toString()));
        return missing;
    }

    private boolean leadsSomewhere(Link link) {
        return switch (link.kind()) {
            case 'e' -> content.entries().stream().anyMatch(entry -> entry.id().equals(link.target()));
            case 'd' -> content.deposits().stream().anyMatch(deposit -> deposit.id().equals(link.target()));
            case 'g' -> Integer.parseInt(link.target()) < content.guidePages().size();
            default -> false;
        };
    }

    private static List<String> wrongPictures(BookContent content) {
        return content.entries().stream().flatMap(entry -> entry.pictures().stream())
                .filter(picture -> picture.recipe().isPresent()).filter(picture -> !matches(picture))
                .map(picture -> picture.recipe().get().toString()).toList();
    }

    private static boolean matches(BookContent.Picture picture) {
        JsonObject recipe = json("/data/realisticores/recipe/" + picture.recipe().orElseThrow().getPath() + ".json");
        List<BookContent.Amount> shown = Stream.concat(Stream.of(picture.input()), picture.extra().stream()).toList();
        List<JsonObject> used = ingredients(recipe);
        JsonObject result = recipe.getAsJsonObject("result");
        boolean same = shown.size() == used.size() && picture.output().item().toString()
                .equals(result.get("id").getAsString()) && picture.output().count() == count(result);
        for (int i = 0; same && i < shown.size(); i++) {
            JsonElement item = used.get(i).get("item");
            same = shown.get(i).count() == count(used.get(i))
                    && (item == null || item.getAsString().equals(shown.get(i).item().toString()));
        }
        return same;
    }

    private static List<JsonObject> ingredients(JsonObject recipe) {
        if (recipe.has("ingredients")) {
            return recipe.getAsJsonArray("ingredients").asList().stream().map(JsonElement::getAsJsonObject).toList();
        }
        if (recipe.has("material")) {
            JsonObject material = recipe.getAsJsonObject("material");
            material.add("count", recipe.get("material_count"));
            return List.of(material, recipe.getAsJsonObject("catalyst"));
        }
        return Stream.of("ingredient", "primary", "secondary").filter(recipe::has).map(recipe::getAsJsonObject)
                .toList();
    }

    private static int count(JsonObject stack) {
        return stack.has("count") ? stack.get("count").getAsInt() : 1;
    }

    @Test
    void everyOreOfTheRegistryHasAnEntry() {
        Set<String> covered = content.entries().stream().flatMap(entry -> entry.ores().stream())
                .collect(Collectors.toSet());
        assertEquals(OreConfig.registry().ores().keySet(), covered);
    }

    @Test
    void everyTextAndLinkExists() {
        assertEquals(List.of(), missing(lang));
        assertEquals(List.of(), missing(lang("en_us")));
    }

    @Test
    void bothLanguagesHaveTheSameBook() {
        assertEquals(bookKeys("de_de"), bookKeys("en_us"));
    }

    @Test
    void everyDepositHasANode() {
        assertEquals(OreConfig.registry().deposits().keySet(),
                content.deposits().stream().map(BookContent.DepositNode::id).collect(Collectors.toSet()));
    }

    @Test
    void recipePicturesMatchTheRecipes() {
        assertEquals(List.of(), wrongPictures(content));
    }

    @Test
    void picturesShowNoItemOfAnotherMod() {
        assertEquals(List.of(), content.entries().stream().flatMap(entry -> entry.pictures().stream())
                .flatMap(picture -> Stream.concat(Stream.of(picture.input(), picture.output()),
                        picture.extra().stream()))
                .map(amount -> amount.item().toString()).filter(id -> !id.matches("(minecraft|realisticores):.*"))
                .toList());
    }

    @ParameterizedTest
    @CsvSource({"guide.1.0,magnetite,800", "guide.1.0,galena,60", "deposit.iron_formation.hint2,magnetite,800"})
    void reachesNamedInTheBookAreTrue(String text, String grain, int blocks) {
        assertTrue(lang.get("book.realisticores." + text).contains(String.valueOf(blocks)));
        assertEquals(blocks, longestReach(grain));
    }
}
