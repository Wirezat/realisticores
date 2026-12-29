package de.wirezat.realisticores.compat.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.beachplacer.BeachPlacer;
import de.wirezat.realisticores.kimberlite.KimberlitePipe;
import de.wirezat.realisticores.mafic.MaficIntrusion;
import de.wirezat.realisticores.ore.Deposit;
import de.wirezat.realisticores.ore.DepositRegistry;
import de.wirezat.realisticores.ore.DepositSwitch;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.Deposits;
import de.wirezat.realisticores.ore.Mineral;
import de.wirezat.realisticores.porphyry.PorphyryCopper;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import org.junit.jupiter.api.Test;

class DepositCategoryTest {
    private static final DepositRegistry REGISTRY = DepositRegistry.load();
    private static final String ASSETS = "/assets/realisticores/";

    private static List<DepositCategory.Recipe> porphyry(boolean enabled, String disabledOre) {
        Set<String> ores = REGISTRY.deposits().get(PorphyryCopper.ID).minerals().stream().map(Mineral::ore)
                .filter(ore -> !ore.equals(disabledOre)).collect(Collectors.toSet());
        return DepositCategory.Recipe.all(OreConfig.resolve(REGISTRY, List.of(), List.of(), List.of(),
                Map.of(PorphyryCopper.ID, new DepositSwitch(enabled, ores)), List.of(), mod -> true));
    }

    private static DepositCategory.Recipe page(String deposit) {
        Map<String, DepositSwitch> switches = REGISTRY.deposits().values().stream().collect(Collectors.toMap(
                Deposit::id, d -> new DepositSwitch(true,
                        d.minerals().stream().map(Mineral::ore).collect(Collectors.toSet()))));
        return DepositCategory.Recipe.all(OreConfig.resolve(REGISTRY, List.of(), List.of(), List.of(), switches,
                List.of(), mod -> true)).stream().filter(recipe -> recipe.deposit().equals(deposit)).findFirst()
                .orElseThrow();
    }

    private static boolean holds(List<ItemStack> stacks, ItemLike item) {
        return stacks.stream().anyMatch(stack -> stack.is(item.asItem()));
    }

    private static JsonObject lang(String language) throws IOException {
        try (Reader reader = new InputStreamReader(DepositCategoryTest.class.getResourceAsStream(
                ASSETS + "lang/" + language + ".json"), StandardCharsets.UTF_8)) {
            return JsonParser.parseReader(reader).getAsJsonObject();
        }
    }

    @Test
    void showsEveryBlockOfAnOreInOneSlot() {
        List<DepositCategory.Recipe> recipes = porphyry(true, "");
        assertEquals(1, recipes.size());
        assertEquals(7, recipes.getFirst().ores().size());
        assertTrue(recipes.getFirst().ores().stream().anyMatch(stacks -> stacks.stream()
                .filter(stack -> stack.getItem() instanceof BlockItem).count() == 4));
    }

    @Test
    void showsTheRawMaterialInTheSlotOfItsOre() {
        assertTrue(porphyry(true, "").getFirst().ores().stream().anyMatch(stacks ->
                holds(stacks, ModBlocks.MALACHITE_ORE) && holds(stacks, ModItems.MALACHITE)));
        assertTrue(porphyry(true, "malachite").getFirst().ores().stream()
                .noneMatch(stacks -> holds(stacks, ModItems.MALACHITE)));
    }

    @Test
    void findsReplaceTheDropsOfTheBlock() {
        List<List<ItemStack>> ores = page(BeachPlacer.ID).ores();
        assertTrue(ores.stream().anyMatch(stacks -> holds(stacks, ModItems.ZIRCON)));
        assertTrue(ores.stream().noneMatch(stacks -> holds(stacks, Items.SAND)));
    }

    @Test
    void listsARockOnThePageOfEveryDepositItFormsIn() {
        assertTrue(holds(page(PorphyryCopper.ID).rocks(), ModBlocks.GOSSAN));
        assertTrue(holds(page(MaficIntrusion.ID).rocks(), ModBlocks.GOSSAN));
    }

    @Test
    void listsWhatARockDropsOnTheSide() {
        assertTrue(holds(page(KimberlitePipe.ID).rocks(), ModItems.PYROPE));
    }

    @Test
    void leavesOutDisabledDepositsAndOres() {
        assertTrue(porphyry(false, "").isEmpty());
        assertEquals(6, porphyry(true, "pyrite").getFirst().ores().size());
    }

    @Test
    void everyDepositHasTextsThatFit() throws IOException {
        for (String language : List.of("en_us", "de_de")) {
            JsonObject lang = lang(language);
            for (DepositType type : Deposits.ALL) {
                String key = "jei.realisticores.deposit." + type.id();
                assertTrue(lang.has(key + ".name"), language + " " + key);
                assertTrue(lang.has(key + ".text"), language + " " + key);
                assertTrue(lang.get(key + ".text").getAsString().length() <= 270, language + " " + key);
            }
        }
        for (DepositType type : Deposits.ALL) {
            assertNotNull(DepositCategoryTest.class.getResource(
                    ASSETS + "textures/gui/deposit/" + type.id() + ".png"), type.id());
        }
    }
}
