package de.wirezat.realisticores.datagen;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

class MetalRecipesTest {
    private static Path data(String path) throws URISyntaxException {
        URL url = MetalRecipesTest.class.getResource("/data/" + path);
        assertNotNull(url, path);
        return Path.of(url.toURI());
    }

    private static JsonObject read(Path file) throws IOException {
        return JsonParser.parseString(Files.readString(file)).getAsJsonObject();
    }

    private static JsonObject recipe(String name) throws IOException, URISyntaxException {
        return read(data("realisticores/recipe/" + name + ".json"));
    }

    private static Map<String, JsonObject> recipes() throws IOException, URISyntaxException {
        Map<String, JsonObject> recipes = new TreeMap<>();
        Path root = data("realisticores/recipe");
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                recipes.put(root.relativize(file).toString().replace(".json", ""), read(file));
            }
        }
        return recipes;
    }

    private static String type(JsonObject recipe) {
        return recipe.get("type").getAsString();
    }

    private static String stack(JsonObject recipe, String field) {
        if (!recipe.has(field)) {
            return "-";
        }
        JsonObject stack = recipe.getAsJsonObject(field);
        if (stack.has("children")) {
            return stack.get("count").getAsInt() + " " + stack.getAsJsonArray("children").asList().stream()
                    .map(child -> child.getAsJsonObject().get("item").getAsString().replace("realisticores:", ""))
                    .collect(Collectors.joining("+"));
        }
        String id = stack.has("tag") ? "#" + stack.get("tag").getAsString()
                : stack.get(stack.has("id") ? "id" : "item").getAsString();
        int count = stack.has("count") ? stack.get("count").getAsInt() : 1;
        return count + " " + id.replace("realisticores:", "").replace("#minecraft:", "#");
    }

    private static void assertModCondition(JsonObject recipe) {
        String mod = recipe.getAsJsonObject("result").get("id").getAsString().split(":")[0];
        if (!Set.of("minecraft", "realisticores").contains(mod)) {
            String conditions = recipe.get("neoforge:conditions").toString();
            assertTrue(conditions.contains("neoforge:mod_loaded") && conditions.contains(mod), conditions);
        }
    }

    @ParameterizedTest
    @CsvSource({
            "crucible/malachite, 4 malachite, -, 16 copper_nugget, -, 200",
            "crucible/azurite, 4 azurite, -, 16 copper_nugget, -, 200",
            "crucible/roasted_chalcocite, 4 roasted_chalcocite, -, 24 copper_nugget, -, 200",
            "crucible/cassiterite, 4 cassiterite, -, 24 tin_nugget, -, 200",
            "crucible/copper_ingot, 3 #c:ingots/copper, 1 #c:ingots/tin, 4 bronze_ingot, -, 200",
            "crucible/raw_gold, 4 minecraft:raw_gold, -, 24 minecraft:gold_nugget, -, 200",
            "crucible/raw_silver, 4 raw_silver, -, 24 silver_nugget, -, 200",
            "crucible/stibnite, 4 stibnite, 2 #c:ingots/iron, 24 antimony_nugget, 1 slag, 200",
            "crucible/roasted_sphalerite, 4 roasted_sphalerite, 1 #coals, 16 zinc_nugget, -, 200",
            "crucible/roasted_cobaltite, 4 roasted_cobaltite, 1 #coals, 12 cobalt_nugget, -, 200",
            "crucible/asbolane, 4 asbolane, 1 #coals, 12 cobalt_nugget, -, 200",
            "crucible/pyrolusite, 4 pyrolusite, 1 #coals, 16 manganese_chip, -, 200",
            "crucible/braunite, 4 braunite, 1 #coals, 16 manganese_chip, -, 200",
            "crucible/wad, 4 wad, 1 #coals, 12 manganese_chip, -, 200",
            "crucible/iron_ingot, 4 #c:ingots/iron, 1 #coals, 4 steel_ingot, -, 200",
            "crucible/arsenopyrite, 4 arsenopyrite, -, 16 arsenic_fragment, -, 200",
            "crucible/sperrylite, 4 sperrylite, 1 nitratine, 16 platinum_nugget, 4 palladium_nugget, 200",
            "shaft_furnace/malachite, 4 malachite, 1 #sand, 20 copper_nugget, 1 slag, 200",
            "shaft_furnace/azurite, 4 azurite, 1 #sand, 20 copper_nugget, 1 slag, 200",
            "shaft_furnace/roasted_chalcocite, 4 roasted_chalcocite, 1 #sand, 28 copper_nugget, 1 slag, 200",
            "shaft_furnace/cassiterite, 4 cassiterite, 1 #sand, 28 tin_nugget, 1 slag, 200",
            "shaft_furnace/roasted_chalcopyrite, 4 roasted_chalcopyrite, 1 #sand, 12 copper_nugget, 1 slag, 200",
            "shaft_furnace/raw_hematite, 4 raw_hematite, 1 #sand, 3 iron_bloom, 1 slag, 200",
            "shaft_furnace/raw_magnetite, 4 raw_magnetite, 1 #sand, 3 iron_bloom, 1 slag, 200",
            "shaft_furnace/roasted_limonite, 4 roasted_limonite, 1 #sand, 2 iron_bloom, 1 slag, 200",
            "shaft_furnace/roasted_siderite, 4 roasted_siderite, 1 #sand, 2 iron_bloom, 1 slag, 200",
            "shaft_furnace/roasted_galena, 4 roasted_galena, 1 #sand, 24 lead_nugget, 2 silver_nugget, 200",
            "shaft_furnace/garnierite, 4 garnierite, 1 #sand, 12 nickel_nugget, 1 slag, 200",
            "shaft_furnace/raw_nickel_limonite, 4 raw_nickel_limonite, 1 #sand, 4 nickel_nugget, 1 slag, 200",
            "shaft_furnace/roasted_pentlandite, 4 roasted_pentlandite, 1 #sand, 12 nickel_nugget, 1 slag, 200",
            "shaft_furnace/titanomagnetite, 4 titanomagnetite, 1 salt, 4 vanadium_nugget, 1 slag, 200",
            "crucible/raw_banglum, 4 raw_banglum, -, 16 banglum_nugget, -, 200",
            "crucible/raw_prometheum, 4 raw_prometheum, -, 16 prometheum_nugget, -, 200",
            "crucible/raw_carmot, 4 raw_carmot, 1 #coals, 16 carmot_nugget, -, 200",
            "shaft_furnace/raw_aquarium, 4 raw_aquarium, 1 #sand, 16 aquarium_nugget, 1 slag, 200",
            "shaft_furnace/raw_quadrillum, 4 raw_quadrillum, 1 #sand, 16 quadrillum_nugget, 1 slag, 200"
    })
    void smelterRunsTheRecipeTable(String name, String primary, String secondary, String result, String byproduct,
            int ticks) throws IOException, URISyntaxException {
        JsonObject recipe = recipe(name);
        assertEquals("realisticores:smelter", type(recipe));
        assertEquals(name.substring(0, name.indexOf('/')), recipe.get("station").getAsString());
        assertEquals(primary, stack(recipe, "primary"));
        assertEquals(secondary, stack(recipe, "secondary"));
        assertEquals(result, stack(recipe, "result"));
        assertEquals(byproduct, stack(recipe, "byproduct"));
        assertEquals(ticks, recipe.get("time").getAsInt());
        assertModCondition(recipe);
    }

    @ParameterizedTest
    @CsvSource({
            "malachite, 4 malachite, -, 4 minecraft:copper_ingot, -, false",
            "azurite, 4 azurite, -, 4 minecraft:copper_ingot, -, false",
            "chalcocite, 4 chalcocite+roasted_chalcocite, -, 4 minecraft:copper_ingot, -, false",
            "chalcopyrite, 4 chalcopyrite+roasted_chalcopyrite, -, 4 minecraft:copper_ingot, -, false",
            "cassiterite, 4 cassiterite, -, 4 tin_ingot, -, false",
            "raw_gold, 4 minecraft:raw_gold, -, 4 minecraft:gold_ingot, -, false",
            "raw_silver, 4 raw_silver, -, 4 silver_ingot, -, false",
            "galena, 4 galena+roasted_galena, -, 4 lead_ingot, 4 silver_nugget, false",
            "raw_hematite, 4 raw_hematite, -, 4 minecraft:iron_ingot, -, false",
            "raw_magnetite, 4 raw_magnetite, -, 4 minecraft:iron_ingot, -, false",
            "raw_limonite, 4 raw_limonite+roasted_limonite, -, 4 minecraft:iron_ingot, -, false",
            "raw_siderite, 4 raw_siderite+roasted_siderite, -, 4 minecraft:iron_ingot, -, false",
            "raw_meteoric_iron, 4 raw_meteoric_iron, -, 4 minecraft:iron_ingot, -, false",
            "magnetitite, 4 magnetitite, -, 4 minecraft:iron_ingot, -, false",
            "titanomagnetite, 4 titanomagnetite, -, 4 minecraft:iron_ingot, 4 vanadium_nugget, false",
            "pyrolusite, 4 pyrolusite, -, 4 manganese_flakes, -, false",
            "braunite, 4 braunite, -, 4 manganese_flakes, -, false",
            "wad, 4 wad, -, 4 manganese_flakes, -, false",
            "sphalerite, 4 sphalerite+roasted_sphalerite, -, 4 zinc_ingot, -, false",
            "stibnite, 4 stibnite, -, 4 antimony_ingot, -, false",
            "arsenopyrite, 4 arsenopyrite, -, 4 arsenic_chunk, -, false",
            "garnierite, 4 garnierite, -, 4 nickel_ingot, -, false",
            "pentlandite, 4 pentlandite+roasted_pentlandite, -, 4 nickel_ingot, -, false",
            "raw_nickel_limonite, 4 raw_nickel_limonite, -, 4 nickel_ingot, -, false",
            "cobaltite, 4 cobaltite+roasted_cobaltite, -, 4 cobalt_ingot, -, false",
            "asbolane, 4 asbolane, -, 4 cobalt_ingot, -, false",
            "bauxite, 4 bauxite, -, 4 aluminum_ingot, -, false",
            "ilmenite, 4 ilmenite, -, 4 titanium_ingot, -, false",
            "chromite, 4 chromite, -, 4 chromium_chunk, -, false",
            "wolframite, 4 wolframite, -, 4 tungsten_ingot, -, false",
            "scheelite, 4 scheelite, -, 4 tungsten_ingot, -, false",
            "molybdenite, 4 molybdenite, -, 4 molybdenum_ingot, -, false",
            "zircon, 4 zircon, -, 4 zirconium_ingot, -, false",
            "lithium_salt, 4 lithium_salt, -, 4 lithium_ingot, -, false",
            "zinnwaldite, 4 zinnwaldite, -, 4 lithium_ingot, -, false",
            "native_platinum, 4 native_platinum, -, 4 platinum_ingot, -, false",
            "sperrylite, 4 sperrylite, -, 4 platinum_ingot, 4 palladium_nugget, false",
            "raw_osmium, 4 raw_osmium, -, 4 osmium_ingot, -, false",
            "raw_iridium, 4 raw_iridium, -, 4 iridium_ingot, -, false",
            "raw_uranium, 4 raw_uranium, -, 4 uranium_ingot, -, false",
            "monazite, 4 monazite, -, 4 cerium_ingot, 4 thorium_nugget, false",
            "raw_banglum, 4 raw_banglum, -, 4 banglum_ingot, -, false",
            "raw_aquarium, 4 raw_aquarium, -, 4 aquarium_ingot, -, false",
            "raw_quadrillum, 4 raw_quadrillum, -, 4 quadrillum_ingot, -, false",
            "raw_prometheum, 4 raw_prometheum, -, 4 prometheum_ingot, -, false",
            "raw_carmot, 4 raw_carmot, -, 4 carmot_ingot, -, false",
            "raw_runite, 4 raw_runite, -, 4 runite_ingot, -, false",
            "raw_truesilver, 4 raw_truesilver, -, 4 truesilver_ingot, -, true",
            "raw_adamantite, 4 raw_adamantite, -, 4 adamantite_ingot, -, true",
            "raw_orichalcum, 4 raw_orichalcum, -, 4 orichalcum_ingot, -, true",
            "raw_unobtainium, 4 raw_unobtainium, -, 4 unobtainium, -, true",
            "ancient_debris, 4 #c:ingots/gold, 4 minecraft:ancient_debris, 1 minecraft:netherite_ingot, "
                    + "1 minecraft:netherite_scrap, false",
            "netherite_scrap, 4 #c:ingots/gold, 4 minecraft:netherite_scrap, 1 minecraft:netherite_ingot, -, false",
            "slag, 4 slag, -, 3 minecraft:iron_nugget, -, false"
    })
    void phlegethonForgeYieldsWholeIngots(String name, String primary, String secondary, String result,
            String byproduct, boolean star) throws IOException, URISyntaxException {
        smelterRunsTheRecipeTable("phlegethon_forge/" + name, primary, secondary, result, byproduct, 200);
        JsonObject recipe = recipe("phlegethon_forge/" + name);
        assertEquals(star, recipe.has("nether_star") && recipe.get("nether_star").getAsBoolean());
    }

    @ParameterizedTest
    @CsvSource({"crucible/copper_ingot, copper, 270", "phlegethon_forge/netherite_scrap, gold, 360",
            "phlegethon_forge/ancient_debris, gold, 360"})
    void alloysTakeTheirFirstMetalMolten(String name, String metal, int amount) throws IOException, URISyntaxException {
        JsonObject molten = recipe(name).getAsJsonObject("primary_molten");
        assertEquals("c:molten_" + metal, molten.get("tag").getAsString());
        assertEquals(amount, molten.get("amount").getAsInt());
    }

    @Test
    void everyForgeResultHasAColor() throws IOException, URISyntaxException {
        Set<String> colored = read(data("realisticores/data_maps/item/melt_color.json")).getAsJsonObject("values")
                .keySet();
        recipes().forEach((name, recipe) -> {
            if (name.startsWith("phlegethon_forge/")) {
                for (String field : List.of("result", "byproduct")) {
                    if (recipe.has(field)) {
                        String id = recipe.getAsJsonObject(field).get("id").getAsString();
                        assertTrue(colored.contains(id), name + " " + id);
                    }
                }
            }
        });
    }

    @ParameterizedTest
    @CsvSource({"chalcocite, chalcocite", "chalcopyrite, chalcopyrite", "raw_limonite, limonite",
            "raw_siderite, siderite", "galena, galena", "sphalerite, sphalerite", "pentlandite, pentlandite",
            "cobaltite, cobaltite"})
    void campfireAndSmokerRoast(String raw, String mineral) throws IOException, URISyntaxException {
        for (Map.Entry<String, Integer> device : Map.of("campfire", 600, "smoker", 200).entrySet()) {
            JsonObject recipe = recipe(device.getKey() + "/roasted_" + mineral);
            assertEquals(device.getKey().equals("smoker") ? "minecraft:smoking" : "minecraft:campfire_cooking",
                    type(recipe));
            assertEquals("1 " + raw, stack(recipe, "ingredient"));
            assertEquals("1 roasted_" + mineral, stack(recipe, "result"));
            assertEquals(device.getValue(), recipe.get("cookingtime").getAsInt());
        }
    }

    @ParameterizedTest
    @CsvSource({"malachite, 2, copper", "azurite, 2, copper", "chalcocite, 3, copper", "chalcopyrite, 1, copper",
            "malachite_ore, 2, copper", "azurite_ore, 2, copper", "chalcocite_ore, 3, copper",
            "chalcopyrite_ore, 1, copper", "cassiterite, 3, tin"})
    void furnacesYieldFewNuggets(String source, int count, String metal) throws IOException, URISyntaxException {
        String result = count + " " + metal + "_nugget";
        for (Map.Entry<String, Integer> device : Map.of("smelting", 200, "blasting", 100).entrySet()) {
            JsonObject recipe = recipe(metal + "_nugget_from_" + device.getKey() + "_" + source);
            assertEquals("minecraft:" + device.getKey(), type(recipe));
            assertEquals(result, stack(recipe, "result"));
            assertEquals(device.getValue(), recipe.get("cookingtime").getAsInt());
        }
    }

    @ParameterizedTest
    @CsvSource({"titanomagnetite, 5 minecraft:iron_nugget", "magnetitite, 5 minecraft:iron_nugget",
            "raw_runite, 6 runite_nugget"})
    void onlyTheBlastFurnaceSmelts(String source, String result) throws IOException, URISyntaxException {
        String name = result.substring(result.indexOf(result.contains(":") ? ':' : ' ') + 1);
        JsonObject recipe = recipe(name + "_from_blasting_" + source);
        assertEquals("minecraft:blasting", type(recipe));
        assertEquals("1 " + source, stack(recipe, "ingredient"));
        assertEquals(result, stack(recipe, "result"));
        assertEquals(100, recipe.get("cookingtime").getAsInt());
        assertModCondition(recipe);
        assertFalse(recipes().containsKey(name + "_from_smelting_" + source));
    }

    @ParameterizedTest
    @CsvSource({"bauxite, phlegethon_forge", "ilmenite, phlegethon_forge", "scheelite, phlegethon_forge",
            "wolframite, phlegethon_forge", "molybdenite, phlegethon_forge", "zircon, phlegethon_forge",
            "lithium_salt, phlegethon_forge", "zinnwaldite, phlegethon_forge", "chromite, phlegethon_forge",
            "native_platinum, phlegethon_forge", "sperrylite, crucible+phlegethon_forge",
            "raw_uranium, phlegethon_forge", "raw_iridium, phlegethon_forge", "raw_osmium, phlegethon_forge",
            "monazite, phlegethon_forge"})
    void onlyTheseFurnacesSmelt(String ore, String furnaces) throws IOException, URISyntaxException {
        Set<String> found = new TreeSet<>();
        recipes().forEach((name, recipe) -> {
            JsonElement input = recipe.has("station") ? recipe.get("primary")
                    : recipe.has("cookingtime") ? recipe.get("ingredient") : null;
            if (input != null && input.toString().contains("\"realisticores:" + ore + "\"")) {
                found.add(recipe.has("station") ? recipe.get("station").getAsString() : type(recipe));
            }
        });
        assertEquals(furnaces, String.join("+", found));
    }

    @ParameterizedTest
    @ValueSource(strings = {"runite_nugget_from_blasting_raw_runite", "phlegethon_forge/raw_adamantite",
            "phlegethon_forge/raw_orichalcum", "phlegethon_forge/raw_unobtainium",
            "phlegethon_forge/raw_truesilver", "crucible/raw_banglum", "crucible/raw_prometheum", "crucible/raw_carmot",
            "shaft_furnace/raw_aquarium", "shaft_furnace/raw_quadrillum"})
    void fantasyMetalsNeedNoOtherMod(String name) throws IOException, URISyntaxException {
        assertFalse(recipe(name).has("neoforge:conditions"));
    }

    @ParameterizedTest
    @CsvSource({"morkite_crystal, mythicmetals:morkite", "starrite_crystal, mythicmetals:starrite",
            "arcane_crystal_raw, forbidden_arcanus:arcane_crystal", "runic_shard, forbidden_arcanus:rune",
            "stellarite_piece_raw, forbidden_arcanus:stellarite_piece", "lunar_shard, soulsweapons:moonstone"})
    void stonecutterCutsFantasyCrystals(String crystal, String result) throws IOException, URISyntaxException {
        JsonObject recipe = recipe(result.substring(result.indexOf(':') + 1) + "_from_stonecutting_" + crystal);
        assertEquals("minecraft:stonecutting", type(recipe));
        assertEquals("1 " + crystal, stack(recipe, "ingredient"));
        assertEquals("1 " + result, stack(recipe, "result"));
        assertModCondition(recipe);
    }

    @Test
    void noFurnaceCastsForeignIngotsOrCutsCrystals() throws IOException, URISyntaxException {
        recipes().forEach((name, recipe) -> {
            if (type(recipe).equals("minecraft:smelting") || type(recipe).equals("minecraft:blasting")) {
                String result = stack(recipe, "result");
                assertFalse(result.endsWith("_ingot"), name);
                assertFalse(recipe.get("ingredient").toString()
                        .matches(".*(_crystal|_crystal_raw|_shard|_piece_raw)\".*"), name);
            }
        });
    }

    @Test
    void ironOnlyComesFromBloomsAndMeteorites() throws IOException, URISyntaxException {
        recipes().forEach((name, recipe) -> {
            boolean cooks = type(recipe).equals("minecraft:smelting") || type(recipe).equals("minecraft:blasting");
            if (cooks && stack(recipe, "result").contains(" minecraft:iron_")) {
                assertTrue(name.contains("titanomagnetite") || name.contains("magnetitite"), name);
                assertEquals("minecraft:blasting", type(recipe));
            }
        });
    }

    @ParameterizedTest
    @CsvSource({"smelting, 200", "blasting, 100"})
    void vanillaGoldYieldsThreeNuggets(String device, int ticks) throws IOException, URISyntaxException {
        for (String source : List.of("raw_gold", "gold_ore", "deepslate_gold_ore")) {
            JsonObject recipe = read(data("minecraft/recipe/gold_ingot_from_" + device + "_" + source + ".json"));
            assertEquals("minecraft:" + device, type(recipe));
            assertEquals("1 minecraft:" + source, stack(recipe, "ingredient"));
            assertEquals("3 minecraft:gold_nugget", stack(recipe, "result"));
            assertEquals(ticks, recipe.get("cookingtime").getAsInt());
        }
    }

    @Test
    void noStationHasTwoRecipesForOneInput() throws IOException, URISyntaxException {
        Set<String> seen = new HashSet<>();
        recipes().forEach((name, recipe) -> {
            if (type(recipe).equals("realisticores:smelter")) {
                String input = stack(recipe, "primary") + stack(recipe, "secondary");
                assertTrue(seen.add(recipe.get("station") + input.substring(input.indexOf(' '))), name);
            }
        });
        assertEquals(90, seen.size());
    }

    @Test
    void stonePickaxeMinesSilverLeadAndZinc() throws IOException, URISyntaxException {
        String stone = Files.readString(data("minecraft/tags/block/needs_stone_tool.json"));
        String iron = Files.readString(data("minecraft/tags/block/needs_iron_tool.json"));
        for (String block : List.of("vein_quartz_galena_ore", "vein_quartz_silver_ore", "vein_quartz_sphalerite_ore",
                "raw_silver_block")) {
            assertTrue(stone.contains("\"realisticores:" + block + "\""), block);
            assertFalse(iron.contains("\"realisticores:" + block + "\""), block);
        }
    }
}
