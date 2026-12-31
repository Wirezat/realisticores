package de.wirezat.realisticores.ore;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * All ores and deposits shipped with the mod.
 *
 * @param ores ore definitions by id, in the order of the index
 * @param deposits deposits by id, in the order of the index
 */
public record DepositRegistry(Map<String, OreDefinition> ores, Map<String, Deposit> deposits) {
    private static final String ROOT = "/data/realisticores/";

    /**
     * Loads the registry from the mod resources: the index {@code registry.json} names the ore files in
     * {@code ores/} (block, replaced ore tags and blocks, experience range, whether it is a fantasy ore,
     * items found with it) and the deposit files in {@code deposits/} (minerals, indicator minerals and rocks).
     *
     * @return the registry
     * @throws IllegalStateException if a resource is missing or malformed
     */
    public static DepositRegistry load() {
        JsonObject index = read(ROOT + "registry.json");
        Map<String, OreDefinition> ores = new LinkedHashMap<>();
        for (JsonElement id : index.getAsJsonArray("ores")) {
            JsonObject file = read(ROOT + "ores/" + id.getAsString() + ".json");
            JsonArray xp = file.getAsJsonArray("xp");
            ores.put(id.getAsString(), new OreDefinition(id.getAsString(), file.get("block").getAsString(),
                    file.getAsJsonArray("tags").asList().stream().map(JsonElement::getAsString).toList(),
                    xp.get(0).getAsInt(), xp.get(1).getAsInt(),
                    file.has("fantasy") && file.get("fantasy").getAsBoolean(),
                    strings(file, "suppresses"), strings(file, "finds")));
        }
        Map<String, Deposit> deposits = new LinkedHashMap<>();
        for (JsonElement id : index.getAsJsonArray("deposits")) {
            JsonObject file = read(ROOT + "deposits/" + id.getAsString() + ".json");
            deposits.put(id.getAsString(), new Deposit(id.getAsString(), minerals(file.getAsJsonArray("minerals")),
                    file.has("indicators") ? indicators(file.getAsJsonArray("indicators")) : List.of(),
                    strings(file, "rocks")));
        }
        return new DepositRegistry(Collections.unmodifiableMap(ores), Collections.unmodifiableMap(deposits));
    }

    /**
     * Reads an optional list of strings of an ore or deposit file.
     *
     * @param file the ore or deposit file
     * @param key name of the array
     * @return the strings, empty if the file has no such array
     */
    private static List<String> strings(JsonObject file, String key) {
        return file.has(key) ? file.getAsJsonArray(key).asList().stream().map(JsonElement::getAsString).toList()
                : List.of();
    }

    /**
     * Reads the minerals of a deposit file.
     *
     * @param array the minerals array
     * @return the minerals
     */
    private static List<Mineral> minerals(JsonArray array) {
        List<Mineral> minerals = new ArrayList<>();
        for (JsonElement element : array) {
            JsonObject mineral = element.getAsJsonObject();
            List<String> zones = new ArrayList<>();
            mineral.getAsJsonArray("zones").forEach(zone -> zones.add(zone.getAsString()));
            Map<String, String> zoneBlocks = new LinkedHashMap<>();
            if (mineral.has("blocks")) {
                mineral.getAsJsonObject("blocks").entrySet()
                        .forEach(entry -> zoneBlocks.put(entry.getKey(), entry.getValue().getAsString()));
            }
            Map<String, Double> zoneFractions = new LinkedHashMap<>();
            if (mineral.has("fractions")) {
                mineral.getAsJsonObject("fractions").entrySet()
                        .forEach(entry -> zoneFractions.put(entry.getKey(), entry.getValue().getAsDouble()));
            }
            minerals.add(new Mineral(mineral.get("ore").getAsString(), List.copyOf(zones),
                    mineral.get("fraction").getAsDouble(),
                    mineral.has("graded") && mineral.get("graded").getAsBoolean(), Map.copyOf(zoneBlocks),
                    mineral.has("replacement") ? mineral.get("replacement").getAsString() : "",
                    Map.copyOf(zoneFractions)));
        }
        return List.copyOf(minerals);
    }

    /**
     * Reads the indicator minerals of a deposit file.
     *
     * @param array the indicators array
     * @return the indicators, lead first
     */
    private static List<Indicator> indicators(JsonArray array) {
        List<Indicator> indicators = new ArrayList<>();
        for (JsonElement element : array) {
            JsonObject indicator = element.getAsJsonObject();
            indicators.add(new Indicator(indicator.get("id").getAsString(), indicator.get("item").getAsString(),
                    indicator.get("length").getAsDouble(), indicator.get("peak").getAsDouble(),
                    indicator.get("pitch").getAsFloat(),
                    indicator.has("placer") ? Optional.of(placer(indicator.getAsJsonObject("placer")))
                            : Optional.empty(),
                    indicator.has("look") ? Optional.of(look(indicator)) : Optional.empty()));
        }
        return List.copyOf(indicators);
    }

    /**
     * Reads how an indicator mineral looks in the pan.
     *
     * @param indicator an indicator object with a {@code look}: {@code by} is {@code way} or {@code grade},
     *     {@code sprites} the sprite names
     * @return the look
     * @throws IllegalArgumentException naming the indicator if a field is missing, {@code by} is unknown or the
     *     number of sprites does not fit it
     */
    static Look look(JsonObject indicator) {
        JsonObject look = indicator.getAsJsonObject("look");
        String where = "Pan look of indicator " + indicator.get("id").getAsString() + ": ";
        if (!look.has("by") || !look.has("sprites")) {
            throw new IllegalArgumentException(where + "needs by and sprites");
        }
        String by = look.get("by").getAsString();
        if (!by.equals("way") && !by.equals("grade")) {
            throw new IllegalArgumentException(where + "unknown basis " + by + ", expected way or grade");
        }
        List<String> sprites = new ArrayList<>();
        look.getAsJsonArray("sprites").forEach(sprite -> sprites.add(sprite.getAsString()));
        try {
            return new Look(by.equals("way"), sprites);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException(where + e.getMessage(), e);
        }
    }

    /**
     * Reads how an indicator mineral forms placers.
     *
     * @param placer the placer object of an indicator
     * @return share, yield range and optional ore switch
     */
    private static Placer placer(JsonObject placer) {
        JsonArray yield = placer.getAsJsonArray("yield");
        return new Placer(placer.get("share").getAsDouble(), yield.get(0).getAsInt(), yield.get(1).getAsInt(),
                placer.has("ore") ? Optional.of(placer.get("ore").getAsString()) : Optional.empty());
    }

    /**
     * Reads a JSON resource of the mod.
     *
     * @param path path inside the mod jar
     * @return the parsed object
     */
    private static JsonObject read(String path) {
        try (InputStream stream = DepositRegistry.class.getResourceAsStream(path)) {
            if (stream == null) {
                throw new IllegalStateException("Missing resource " + path);
            }
            try (Reader reader = new InputStreamReader(stream, StandardCharsets.UTF_8)) {
                return JsonParser.parseReader(reader).getAsJsonObject();
            }
        } catch (IOException e) {
            throw new IllegalStateException("Cannot read " + path, e);
        }
    }
}
