package de.wirezat.realisticores.smelter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.casting.ModCasting;
import de.wirezat.realisticores.casting.MoltenMetal;
import de.wirezat.realisticores.casting.MoltenMetals;
import de.wirezat.realisticores.casting.TestMetals;
import de.wirezat.realisticores.metal.Metal;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class RecyclingTest {
    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
    private static final Item LEAD = Metal.LEAD.ingot().get();
    private static final Item TIN = Metal.TIN.ingot().get();
    private static final Item ADAMANTITE = Metal.ADAMANTITE.ingot().get();

    private static Map.Entry<TagKey<Item>, List<Holder<Item>>> ingots(String metal, Item item) {
        return Map.entry(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/" + metal)),
                List.of(BuiltInRegistries.ITEM.wrapAsHolder(item)));
    }

    @BeforeAll
    static void bindTags() {
        BuiltInRegistries.ITEM.bindTags(Map.ofEntries(ingots("lead", LEAD), ingots("iron", Items.IRON_INGOT),
                ingots("copper", Items.COPPER_INGOT), ingots(TestMetals.FOREIGN.tag(), Items.NETHER_BRICK),
                ingots("tin", TIN), ingots("test_tin", Items.BRICK),
                ingots("bronze", Metal.BRONZE.ingot().get()),
                ingots(Metal.ADAMANTITE.tag(), ADAMANTITE),
                Map.entry(Recycling.equipment("iron"),
                        List.of(BuiltInRegistries.ITEM.wrapAsHolder(Items.IRON_CHESTPLATE)))));
    }

    private static SmelterRecipe recipe(Station station, Item ore, Item made, boolean star) {
        return new SmelterRecipe(station, SizedIngredient.of(ore, 4), Optional.empty(), new ItemStack(made),
                ItemStack.EMPTY, 200, new StarRule(star, Optional.empty()));
    }

    private static final List<SmelterRecipe> RECIPES = List.of(
            recipe(Station.SHAFT_FURNACE, Items.RAW_COPPER, LEAD, false),
            recipe(Station.SHAFT_FURNACE, Items.RAW_IRON, ModItems.IRON_BLOOM.get(), false),
            recipe(Station.CRUCIBLE, Items.RAW_COPPER, Items.COPPER_INGOT, false),
            recipe(Station.CRUCIBLE, Items.RAW_IRON, TIN, false),
            new SmelterRecipe(Station.CRUCIBLE, SizedIngredient.of(Items.COPPER_INGOT, 3),
                    Optional.of(SizedIngredient.of(TIN, 1)), new ItemStack(Metal.BRONZE.ingot().get(), 4),
                    ItemStack.EMPTY, 200, StarRule.NONE),
            recipe(Station.PHLEGETHON_FORGE, Items.RAW_IRON, Items.IRON_INGOT, false),
            recipe(Station.PHLEGETHON_FORGE, Items.RAW_GOLD, ADAMANTITE, true));

    private static Optional<SmelterRecipe> find(Station station, Item item, int count, boolean smelts, boolean star) {
        return Recycling.of(station, RECIPES, metal -> null).find(new SmelterInput(station, new ItemStack(item, count),
                ItemStack.EMPTY, FluidStack.EMPTY, star), smelts);
    }

    private static SmelterBlockEntity furnace(Station station, Item first, int count, Item second) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("LitTime", 10_000);
        SmelterBlockEntity smelter = new SmelterBlockEntity(BlockPos.ZERO, (switch (station) {
            case CRUCIBLE -> ModBlocks.CRUCIBLE;
            case SHAFT_FURNACE -> ModBlocks.SHAFT_FURNACE;
            case PHLEGETHON_FORGE -> ModBlocks.PHLEGETHON_FORGE;
        }).get().defaultBlockState());
        smelter.loadWithComponents(tag, REGISTRIES);
        smelter.inventory().setStackInSlot(SmelterBlockEntity.PRIMARY_SLOT, new ItemStack(first, count));
        smelter.inventory().setStackInSlot(SmelterBlockEntity.SECONDARY_SLOT, new ItemStack(second));
        return smelter;
    }

    private static void run(SmelterBlockEntity smelter, int ticks, IFluidHandler neighbor) {
        Recycling recycling = Recycling.of(smelter.station(), RECIPES, metal -> null);
        for (int tick = 0; tick < ticks; tick++) {
            SmelterInput input = smelter.input();
            Optional<SmelterRecipe> found =
                    RECIPES.stream().filter(recipe -> recipe.matches(input, null)).findFirst();
            smelter.advance(smelter.choose(found, input, recycling, neighbor), neighbor);
        }
    }

    private static ItemStack content(SmelterBlockEntity smelter, int slot) {
        return smelter.inventory().getStackInSlot(slot);
    }

    @Test
    void aFurnaceMeltsOnlyIngotsOfTheMetalsItWinsFromOre() {
        assertEquals(1, find(Station.SHAFT_FURNACE, LEAD, 1, false, false).orElseThrow().result().getCount());
        assertEquals(4, find(Station.SHAFT_FURNACE, LEAD, 64, false, false).orElseThrow().result().getCount());
        assertTrue(find(Station.SHAFT_FURNACE, Items.IRON_INGOT, 4, false, false).isEmpty());
    }

    @Test
    void aDataPackNamesTheFurnacesOfAMetal() {
        Map<String, String> entries = Map.of(
                "lead", "{\"phlegethon_forge\": {\"nether_star\": true}, \"crucible\": {}}",
                "copper", "{}");
        Function<MoltenMetal, MeltsIn> named = metal -> Optional.ofNullable(entries.get(metal.id()))
                .map(json -> MeltsIn.CODEC.parse(JsonOps.INSTANCE, JsonParser.parseString(json)).getOrThrow())
                .orElse(null);
        Map<Station, Map<String, Boolean>> found = new EnumMap<>(Station.class);
        for (Station station : Station.values()) {
            found.put(station, Recycling.of(station, RECIPES, named).metals().entrySet().stream()
                    .collect(Collectors.toMap(entry -> entry.getKey().id(), Map.Entry::getValue)));
        }
        assertEquals(Map.of(Station.SHAFT_FURNACE, Map.of(),
                Station.CRUCIBLE, Map.of("tin", false, "bronze", false, "lead", false),
                Station.PHLEGETHON_FORGE, Map.of("iron", false, "adamantite", true, "lead", true,
                        "foreign", false)), found);
        assertTrue(MeltsIn.CODEC.parse(JsonOps.INSTANCE,
                JsonParser.parseString("{\"crucible\": {\"nether_star\": true}}")).isError());
    }

    @Test
    void aMetalOfAnotherModMeltsInTheForgeUnlessARecipeMakesIt() {
        assertTrue(find(Station.PHLEGETHON_FORGE, Items.NETHER_BRICK, 1, false, false).isPresent());
        assertTrue(find(Station.CRUCIBLE, Items.NETHER_BRICK, 1, false, false).isEmpty());
        List<SmelterRecipe> recipes = List.of(recipe(Station.CRUCIBLE, Items.RAW_GOLD, Items.NETHER_BRICK, false));
        assertTrue(Recycling.of(Station.PHLEGETHON_FORGE, recipes, metal -> null).metals().isEmpty());
        assertEquals(1, Recycling.of(Station.CRUCIBLE, recipes, metal -> null).metals().size());
    }

    @Test
    void metalsThatNeedTheStarNeedItHereToo() {
        assertTrue(find(Station.PHLEGETHON_FORGE, ADAMANTITE, 1, false, false).isEmpty());
        assertTrue(find(Station.PHLEGETHON_FORGE, ADAMANTITE, 1, false, true).isPresent());
    }

    @Test
    void ingotsOfAnAlloyWaitForEachOtherUnlessTheSwitchIsOnSmelt() {
        assertTrue(find(Station.CRUCIBLE, Items.COPPER_INGOT, 4, false, false).isEmpty());
        assertTrue(find(Station.CRUCIBLE, Items.COPPER_INGOT, 4, true, false).isPresent());
        assertTrue(find(Station.CRUCIBLE, Metal.BRONZE.ingot().get(), 4, false, false).isPresent());
        SmelterBlockEntity crucible = furnace(Station.CRUCIBLE, Items.COPPER_INGOT, 3, TIN);
        run(crucible, 200, null);
        assertTrue(content(crucible, SmelterBlockEntity.RESULT_SLOT).is(Metal.BRONZE.ingot().get()));
        crucible = furnace(Station.CRUCIBLE, Items.COPPER_INGOT, 3, TIN);
        crucible.setSmelts(true);
        run(crucible, 200, null);
        assertEquals(3, content(crucible, SmelterBlockEntity.PRIMARY_SLOT).getCount());
        FluidTank tank = new FluidTank(1000);
        run(crucible, 80, tank);
        assertEquals(270, tank.getFluidAmount());
        tank.setFluid(FluidStack.EMPTY);
        run(crucible, 80, tank);
        assertEquals(90, tank.getFluidAmount());
        assertTrue(content(crucible, SmelterBlockEntity.SECONDARY_SLOT).isEmpty());
    }

    @Test
    void ingotsMeltOnlyIntoSomethingThatTakesTheMetal() {
        SmelterBlockEntity furnace = furnace(Station.SHAFT_FURNACE, LEAD, 1, Items.AIR);
        run(furnace, 300, null);
        run(furnace, 300, new FluidTank(0));
        assertEquals(1, content(furnace, SmelterBlockEntity.PRIMARY_SLOT).getCount());
        FluidTank tank = new FluidTank(1000);
        run(furnace, 80, tank);
        assertEquals(90, tank.getFluidAmount());
    }

    @Test
    void wornEquipmentGivesOneIngot() {
        SmelterBlockEntity forge = furnace(Station.PHLEGETHON_FORGE, Items.IRON_CHESTPLATE, 1, Items.AIR);
        content(forge, SmelterBlockEntity.PRIMARY_SLOT).setDamageValue(200);
        run(forge, 200, null);
        assertTrue(ItemStack.matches(new ItemStack(Items.IRON_INGOT), content(forge, SmelterBlockEntity.RESULT_SLOT)));
        assertTrue(content(forge, SmelterBlockEntity.PRIMARY_SLOT).isEmpty());
    }

    @Test
    void whatLiesInTheSecondSlotIsThrownFromThere() {
        SmelterBlockEntity crucible = furnace(Station.CRUCIBLE, Items.AIR, 1, TIN);
        crucible.setSmelts(true);
        run(crucible, 10, new FluidTank(1000));
        assertEquals(List.of(Items.AIR, TIN),
                List.of(crucible.run(true).primary(), crucible.run(true).secondary()));
    }

    @Test
    void theSwitchIsOnMixAtFirstAndSurvivesSaving() {
        SmelterBlockEntity crucible = furnace(Station.CRUCIBLE, Items.AIR, 1, Items.AIR);
        assertFalse(crucible.smelts());
        crucible.setSmelts(true);
        SmelterBlockEntity loaded = furnace(Station.CRUCIBLE, Items.AIR, 1, Items.AIR);
        loaded.loadWithComponents(crucible.saveWithoutMetadata(REGISTRIES), REGISTRIES);
        assertTrue(loaded.smelts());
    }

    @Test
    void theForgeMakesNetheriteFromMoltenGoldAndLeavesTheIngots() {
        Fluid gold = ModCasting.METALS.stream().filter(metal -> metal.id().equals("gold")).findFirst().orElseThrow()
                .source().get();
        SmelterRecipe netherite = new SmelterRecipe(Station.PHLEGETHON_FORGE, SizedIngredient.of(Items.GOLD_INGOT, 4),
                Optional.of(SizedFluidIngredient.of(gold, 360)),
                Optional.of(SizedIngredient.of(Items.NETHERITE_SCRAP, 1)), new ItemStack(Items.NETHERITE_INGOT),
                ItemStack.EMPTY, 200, StarRule.NONE);
        CompoundTag tag = furnace(Station.PHLEGETHON_FORGE, Items.GOLD_INGOT, 4, Items.NETHERITE_SCRAP)
                .saveWithoutMetadata(REGISTRIES);
        CompoundTag fluid = new CompoundTag();
        fluid.put("Fluid", new FluidStack(gold, 360).save(REGISTRIES));
        tag.put("Molten", fluid);
        SmelterBlockEntity forge = furnace(Station.PHLEGETHON_FORGE, Items.AIR, 1, Items.AIR);
        forge.loadWithComponents(tag, REGISTRIES);
        IFluidHandler top = forge.fluidHandler(Direction.UP);
        assertNotNull(top);
        assertEquals(360, top.getFluidInTank(0).getAmount());
        for (int tick = 0; tick < 200; tick++) {
            forge.advance(Optional.of(netherite).filter(recipe -> recipe.matches(forge.input(), null)), null);
            if (tick == 10) {
                assertEquals(List.of(Items.AIR, Items.NETHERITE_SCRAP),
                        List.of(forge.run(false).primary(), forge.run(false).secondary()));
            }
        }
        assertTrue(top.getFluidInTank(0).isEmpty());
        assertEquals(4, content(forge, SmelterBlockEntity.PRIMARY_SLOT).getCount());
        assertTrue(content(forge, SmelterBlockEntity.SECONDARY_SLOT).isEmpty());
        assertTrue(content(forge, SmelterBlockEntity.RESULT_SLOT).is(Items.NETHERITE_INGOT));
        assertNull(furnace(Station.SHAFT_FURNACE, Items.AIR, 1, Items.AIR).fluidHandler(Direction.UP));
    }

    @Test
    void goldOfAnotherModBecomesOursInTheForge() {
        Fluid gold = ModCasting.METALS.stream().filter(metal -> metal.id().equals("gold")).findFirst().orElseThrow()
                .source().get();
        SmelterBlockEntity forge = furnace(Station.PHLEGETHON_FORGE, Items.AIR, 1, Items.AIR);
        IFluidHandler top = forge.fluidHandler(Direction.UP);
        CompoundTag saved = new CompoundTag();
        CompoundTag fluid = new CompoundTag();
        fluid.put("Fluid", new FluidStack(Fluids.LAVA, 360).save(REGISTRIES));
        saved.put("Molten", fluid);
        TestMetals.withTags(Map.of("molten_gold", List.of(Fluids.LAVA)), () -> {
            forge.loadWithComponents(saved, REGISTRIES);
            assertTrue(FluidStack.matches(new FluidStack(gold, 360), top.getFluidInTank(0)));
        });
    }

    @Test
    void aRecipeTakesEveryLiquidOfTheMetalItNames() {
        SmelterRecipe recipe = new SmelterRecipe(Station.CRUCIBLE, SizedIngredient.of(Items.GOLD_INGOT, 4),
                Optional.of(SizedFluidIngredient.of(Fluids.LAVA, 360)), Optional.empty(), new ItemStack(TIN),
                ItemStack.EMPTY, 200, StarRule.NONE);
        TestMetals.withTags(Map.of("molten_gold", List.of(Fluids.LAVA)), () -> {
            FluidStack gold = MoltenMetals.main(new FluidStack(Fluids.LAVA, 360));
            assertFalse(gold.is(Fluids.LAVA));
            assertTrue(recipe.takes(gold));
            assertTrue(recipe.accepts(gold.copyWithAmount(1)));
            assertFalse(recipe.takes(gold.copyWithAmount(359)));
            assertFalse(recipe.takes(TestMetals.water(360)));
        });
    }

    @Test
    void restsOfTheSameMetalAreAddedUpOnceItsLiquidsAreJoined() {
        CompoundTag rests = new CompoundTag();
        rests.putInt("minecraft:lava", 30);
        rests.putInt("realisticores:molten_gold", 40);
        CompoundTag saved = new CompoundTag();
        saved.put("Rests", rests);
        SmelterBlockEntity crucible = furnace(Station.CRUCIBLE, Items.AIR, 1, Items.AIR);
        crucible.loadWithComponents(saved, REGISTRIES);
        TestMetals.withTags(Map.of("molten_gold", List.of(Fluids.LAVA)), () -> {
            crucible.refresh(REGISTRIES);
            CompoundTag joined = crucible.saveWithoutMetadata(REGISTRIES).getCompound("Rests");
            assertEquals(70, joined.getInt("realisticores:molten_gold"));
            assertEquals(1, joined.size());
        });
    }

    @Test
    void onlyWhatWasNotDrainedIsLeftOfAMetalNobodyKnowsAnyMore() {
        CompoundTag saved = new CompoundTag();
        TestMetals.withTags(Map.of("molten_test_tin", List.of(Fluids.LAVA)), () -> {
            Product product = new Product(new HashMap<>());
            product.set(new ItemStack(Items.BRICK, 4), 120);
            assertEquals(270, product.drain(270, false));
            saved.merge(product.save(REGISTRIES));
        });
        Product product = new Product(new HashMap<>());
        product.load(saved, REGISTRIES);
        assertTrue(product.liquid().isEmpty());
        assertTrue(ItemStack.matches(new ItemStack(Items.BRICK), product.solid(false)));
    }

    @Test
    void furnacesMayBeNamedForAnyLiquidOfAMetal() {
        TestMetals.withTags(Map.of("molten_steel", List.of(Fluids.LAVA)), () -> TestMetals.withEntry(
                ModSmelter.MELTS_IN, Fluids.LAVA, new MeltsIn(Map.of(Station.SHAFT_FURNACE, false)),
                () -> assertTrue(Recycling.of(Station.SHAFT_FURNACE, new RecipeManager(REGISTRIES)).metals().keySet()
                        .stream().anyMatch(metal -> metal.tag().equals("steel")))));
    }
}
