package de.wirezat.realisticores.smelter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.casting.ModCasting;
import de.wirezat.realisticores.casting.TestMetals;
import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.metal.Metal;
import java.util.List;
import java.util.Map;
import java.util.Optional;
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
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.common.crafting.SizedIngredient;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.IFluidHandler;
import net.neoforged.neoforge.fluids.capability.IFluidHandler.FluidAction;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MoltenRunTest {
    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private SmelterBlockEntity smelter = smelter(100_000);

    private static Map.Entry<TagKey<Item>, List<Holder<Item>>> tag(String path, Item item) {
        return Map.entry(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path)),
                List.of(BuiltInRegistries.ITEM.wrapAsHolder(item)));
    }

    @BeforeAll
    static void bindTags() {
        BuiltInRegistries.ITEM.bindTags(Map.ofEntries(tag("nuggets/gold", Items.GOLD_NUGGET),
                tag("ingots/gold", Items.GOLD_INGOT), tag("nuggets/silver", Metal.SILVER.nugget().get()),
                tag("ingots/" + TestMetals.FOREIGN.tag(), Items.NETHER_BRICK),
                tag("ingots/test_tin", Items.BRICK), tag("slag", ModItems.SLAG.get())));
    }

    private static SmelterBlockEntity smelter(int litTime) {
        CompoundTag tag = new CompoundTag();
        tag.putInt("LitTime", litTime);
        return loaded(tag);
    }

    private static SmelterBlockEntity loaded(CompoundTag tag) {
        SmelterBlockEntity smelter =
                new SmelterBlockEntity(BlockPos.ZERO, ModBlocks.CRUCIBLE.get().defaultBlockState());
        smelter.loadWithComponents(tag, REGISTRIES);
        return smelter;
    }

    private static Optional<SmelterRecipe> recipe(ItemStack result, ItemStack byproduct) {
        return Optional.of(new SmelterRecipe(Station.CRUCIBLE, SizedIngredient.of(Items.RAW_GOLD, 4),
                Optional.empty(), result, byproduct, 200, StarRule.NONE));
    }

    private static Fluid molten(String id) {
        return ModCasting.METALS.stream().filter(metal -> metal.id().equals(id)).findFirst().orElseThrow()
                .source().get();
    }

    private void run(int ticks, Optional<SmelterRecipe> recipe, IFluidHandler neighbor) {
        for (int tick = 0; tick < ticks; tick++) {
            boolean enough = smelter.inventory().getStackInSlot(SmelterBlockEntity.PRIMARY_SLOT).getCount() >= 4;
            smelter.advance(recipe.filter(any -> enough), neighbor);
        }
    }

    private void load(int ores) {
        smelter.inventory().setStackInSlot(SmelterBlockEntity.PRIMARY_SLOT, new ItemStack(Items.RAW_GOLD, ores));
    }

    private ItemStack output(int slot) {
        return smelter.inventory().getStackInSlot(slot);
    }

    private void assertOutput(int slot, Item item, int count) {
        assertEquals(count, output(slot).getCount());
        assertTrue(count == 0 || output(slot).is(item), output(slot).toString());
    }

    @Test
    void theMenuKnowsMetalAmountAndCooling() {
        load(4);
        run(90, recipe(new ItemStack(Items.GOLD_INGOT, 4), new ItemStack(Metal.SILVER.nugget().get(), 3)), null);
        SmelterMenu.Molten metal = SmelterMenu.molten(smelter.data(), SmelterMenu.MoltenPlace.RESULT);
        assertTrue(metal.stack().is(molten("gold")));
        assertEquals(360, metal.stack().getAmount());
        assertEquals(110, metal.left());
        assertEquals(120, metal.total());
        assertEquals(30, SmelterMenu.molten(smelter.data(), SmelterMenu.MoltenPlace.BYPRODUCT).stack().getAmount());
        assertTrue(SmelterMenu.molten(smelter.data(), SmelterMenu.MoltenPlace.INPUT).stack().isEmpty());
    }

    @Test
    void aRecipeForTheIngotOfAnotherModGivesItsLiquid() {
        load(4);
        run(90, recipe(new ItemStack(Items.NETHER_BRICK, 4), ItemStack.EMPTY), null);
        assertTrue(FluidStack.matches(TestMetals.water(360),
                SmelterMenu.molten(smelter.data(), SmelterMenu.MoltenPlace.RESULT).stack()));
    }

    @Test
    void aProductStaysWhenItsMetalIsGoneAfterAReload() {
        load(4);
        Optional<SmelterRecipe> recipe = recipe(new ItemStack(Items.BRICK, 4), ItemStack.EMPTY);
        TestMetals.withTags(Map.of("molten_test_tin", List.of(Fluids.LAVA)), () -> {
            run(90, recipe, null);
            assertEquals(360, SmelterMenu.molten(smelter.data(), SmelterMenu.MoltenPlace.RESULT).stack().getAmount());
        });
        smelter.refresh(REGISTRIES);
        assertTrue(SmelterMenu.molten(smelter.data(), SmelterMenu.MoltenPlace.RESULT).stack().isEmpty());
        run(110, recipe, null);
        assertOutput(SmelterBlockEntity.RESULT_SLOT, Items.BRICK, 4);
    }

    private MachineRun.State state(boolean connected) {
        return smelter.run(connected).state();
    }

    @Test
    void aRunMeltsThenCoolsAndTheNextOneFollowsAtOnce() {
        load(8);
        Optional<SmelterRecipe> recipe = recipe(new ItemStack(Items.GOLD_INGOT, 4), ItemStack.EMPTY);
        run(79, recipe, null);
        assertEquals(MachineRun.State.RUNNING, state(false));
        run(1, recipe, null);
        assertEquals(MachineRun.State.COOLING, state(false));
        run(60, recipe, null);
        assertEquals(60, smelter.run(false).progress());
        assertEquals(120, smelter.run(false).total());
        run(60, recipe, null);
        assertEquals(MachineRun.State.RUNNING, state(false));
    }

    @Test
    void metalThatWaitsForATundishDoesNotCoolYet() {
        load(4);
        FluidTank full = new FluidTank(0);
        run(90, recipe(new ItemStack(Items.GOLD_INGOT, 4), ItemStack.EMPTY), full);
        assertEquals(MachineRun.State.COOLING, state(true));
        assertEquals(0, smelter.run(true).total());
    }

    @Test
    void withoutNeighborARunYieldsTheRecipeAfterItsWholeTime() {
        load(8);
        Optional<SmelterRecipe> recipe = recipe(new ItemStack(Items.GOLD_INGOT, 4), ItemStack.EMPTY);
        run(80, recipe, null);
        assertEquals(4, output(SmelterBlockEntity.PRIMARY_SLOT).getCount());
        run(119, recipe, null);
        assertTrue(output(SmelterBlockEntity.RESULT_SLOT).isEmpty());
        run(1, recipe, null);
        assertOutput(SmelterBlockEntity.RESULT_SLOT, Items.GOLD_INGOT, 4);
        run(200, recipe, null);
        assertOutput(SmelterBlockEntity.RESULT_SLOT, Items.GOLD_INGOT, 8);
    }

    @Test
    void neighborTakesEverythingAndTheNextRunFollowsAtOnce() {
        load(8);
        FluidTank tank = new FluidTank(1000);
        run(160, recipe(new ItemStack(Items.GOLD_INGOT, 4), ItemStack.EMPTY), tank);
        assertEquals(720, tank.getFluidAmount());
        assertTrue(output(SmelterBlockEntity.RESULT_SLOT).isEmpty());
    }

    @Test
    void restBecomesNuggetsAndPouringStartsTheTimeAnew() {
        load(4);
        FluidTank tank = new FluidTank(105);
        Optional<SmelterRecipe> recipe = recipe(new ItemStack(Items.GOLD_INGOT, 4), ItemStack.EMPTY);
        run(80 + 139, recipe, tank);
        assertEquals(100, tank.getFluidAmount());
        tank.setFluid(FluidStack.EMPTY);
        run(1 + 139, recipe, tank);
        assertEquals(100, tank.getFluidAmount());
        assertTrue(output(SmelterBlockEntity.RESULT_SLOT).isEmpty());
        run(1, recipe, tank);
        assertOutput(SmelterBlockEntity.RESULT_SLOT, Items.GOLD_NUGGET, 16);
    }

    @Test
    void metalWithoutANuggetLeavesInWholeIngots() {
        load(4);
        FluidTank tank = new FluidTank(200);
        run(80 + 140, recipe(new ItemStack(Items.NETHER_BRICK, 4), ItemStack.EMPTY), tank);
        assertEquals(180, tank.getFluidAmount());
        assertOutput(SmelterBlockEntity.RESULT_SLOT, Items.NETHER_BRICK, 2);
    }

    @Test
    void solidResultStaysAndTakesTheWholeTime() {
        load(4);
        FluidTank tank = new FluidTank(1000);
        Optional<SmelterRecipe> recipe = recipe(new ItemStack(Metal.TUNGSTEN.ingot().get(), 4), ItemStack.EMPTY);
        run(199, recipe, tank);
        assertTrue(output(SmelterBlockEntity.RESULT_SLOT).isEmpty());
        run(1, recipe, tank);
        assertOutput(SmelterBlockEntity.RESULT_SLOT, Metal.TUNGSTEN.ingot().get(), 4);
        assertTrue(tank.isEmpty());
    }

    @Test
    void slagIsSolidAtOnce() {
        load(4);
        run(80, recipe(new ItemStack(Items.GOLD_NUGGET, 20), new ItemStack(ModItems.SLAG.get())), null);
        assertOutput(SmelterBlockEntity.BYPRODUCT_SLOT, ModItems.SLAG.get(), 1);
        assertTrue(output(SmelterBlockEntity.RESULT_SLOT).isEmpty());
    }

    @Test
    void byproductRunsOutEvenIfTheMainMetalFindsNoRoom() {
        load(4);
        FluidTank silverOnly = new FluidTank(1000, stack -> stack.is(molten("silver")));
        run(80, recipe(new ItemStack(Items.GOLD_NUGGET, 24), new ItemStack(Metal.SILVER.nugget().get(), 2)),
                silverOnly);
        assertEquals(20, silverOnly.getFluidAmount());
        run(140, Optional.empty(), silverOnly);
        assertOutput(SmelterBlockEntity.RESULT_SLOT, Items.GOLD_NUGGET, 24);
    }

    @Test
    void coldMetalThatDoesNotFitWaitsAndCanStillBeDrained() {
        smelter = smelter(100);
        load(4);
        smelter.inventory().setStackInSlot(SmelterBlockEntity.RESULT_SLOT, new ItemStack(Items.GOLD_INGOT, 2));
        FluidTank tank = new FluidTank(20);
        run(2000, recipe(new ItemStack(Items.GOLD_INGOT, 4), ItemStack.EMPTY), tank);
        assertOutput(SmelterBlockEntity.RESULT_SLOT, Items.GOLD_INGOT, 2);
        IFluidHandler outlet = smelter.fluidHandler(Direction.WEST);
        assertEquals(340, outlet.drain(1000, FluidAction.EXECUTE).getAmount());
        assertNull(smelter.fluidHandler(Direction.EAST));
    }

    @Test
    void fullSlotAndFullNeighborKeepARunFromBeginning() {
        load(4);
        smelter.inventory().setStackInSlot(SmelterBlockEntity.RESULT_SLOT, new ItemStack(Items.GOLD_INGOT, 64));
        FluidTank full = new FluidTank(1000);
        full.setFluid(new FluidStack(molten("gold"), 1000));
        Optional<SmelterRecipe> recipe = recipe(new ItemStack(Items.GOLD_INGOT, 4), ItemStack.EMPTY);
        run(80, recipe, full);
        assertEquals(4, output(SmelterBlockEntity.PRIMARY_SLOT).getCount());
        full.setFluid(FluidStack.EMPTY);
        run(80, recipe, full);
        assertEquals(360, full.getFluidAmount());
    }

    @Test
    void nuggetsThatWouldNotFitKeepARunFromBeginning() {
        load(4);
        smelter.inventory().setStackInSlot(SmelterBlockEntity.RESULT_SLOT, new ItemStack(Items.GOLD_INGOT, 4));
        Optional<SmelterRecipe> recipe = recipe(new ItemStack(Items.GOLD_INGOT, 4), ItemStack.EMPTY);
        run(80, recipe, new FluidTank(0));
        assertEquals(4, output(SmelterBlockEntity.PRIMARY_SLOT).getCount());
        run(80, recipe, null);
        assertTrue(output(SmelterBlockEntity.PRIMARY_SLOT).isEmpty());
    }

    @Test
    void moreThanTheFurnaceHoldsStaysSolid() {
        load(4);
        FluidTank tank = new FluidTank(1000);
        run(200, recipe(new ItemStack(Items.GOLD_INGOT, 5), ItemStack.EMPTY), tank);
        assertTrue(tank.isEmpty());
        assertOutput(SmelterBlockEntity.RESULT_SLOT, Items.GOLD_INGOT, 5);
    }

    @ParameterizedTest
    @CsvSource({"minecraft:gold_ingot, 15, minecraft:gold_nugget, 34, 365",
            "minecraft:nether_brick, 150, minecraft:nether_brick, 2, 390"})
    void metalATankRefusesStaysAndNothingIsLost(String made, int accepted, String cooled, int count, int next) {
        load(4);
        FluidTank odd = new FluidTank(1000) {
            @Override
            public int fill(FluidStack resource, FluidAction action) {
                return super.fill(action.execute() ? resource.copyWithAmount(accepted) : resource, action);
            }
        };
        Optional<SmelterRecipe> recipe =
                recipe(new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(made)), 4), ItemStack.EMPTY);
        run(80, recipe, odd);
        assertEquals(accepted, odd.getFluidAmount());
        assertEquals(360 - accepted, smelter.fluidHandler(Direction.WEST).getFluidInTank(0).getAmount());
        run(140, recipe, new FluidTank(0));
        assertOutput(SmelterBlockEntity.RESULT_SLOT, BuiltInRegistries.ITEM.get(ResourceLocation.parse(cooled)),
                count);
        smelter = loaded(smelter.saveWithoutMetadata(REGISTRIES));
        CompoundTag lit = smelter.saveWithoutMetadata(REGISTRIES);
        lit.putInt("LitTime", 1000);
        smelter = loaded(lit);
        load(4);
        FluidTank tank = new FluidTank(1000);
        run(80, recipe, tank);
        assertEquals(next, tank.getFluidAmount());
    }

    @Test
    void aRestOfTheByproductJoinsTheNextRunOfThatMetal() {
        load(4);
        FluidTank odd = new FluidTank(15, stack -> stack.is(molten("silver"))) {
            @Override
            public int fill(FluidStack resource, FluidAction action) {
                return action.simulate() && isFluidValid(resource) && isEmpty() ? resource.getAmount()
                        : super.fill(resource, action);
            }
        };
        ItemStack silver = new ItemStack(Metal.SILVER.nugget().get(), 2);
        run(220, recipe(new ItemStack(Items.GOLD_INGOT, 4), silver), odd);
        assertEquals(15, odd.getFluidAmount());
        load(4);
        FluidTank tank = new FluidTank(1000);
        run(10, recipe(silver, ItemStack.EMPTY), tank);
        assertEquals(25, SmelterMenu.molten(smelter.data(), SmelterMenu.MoltenPlace.RESULT).stack().getAmount());
        run(70, recipe(silver, ItemStack.EMPTY), tank);
        assertEquals(25, tank.getFluidAmount());
    }

    @Test
    void whatWasDrainedDoesNotComeBackWhenTheTagIsGoneAfterLoading() {
        load(4);
        run(90, recipe(new ItemStack(Items.GOLD_INGOT, 4), ItemStack.EMPTY), null);
        smelter.fluidHandler(Direction.WEST).drain(100, FluidAction.EXECUTE);
        CompoundTag saved = smelter.saveWithoutMetadata(REGISTRIES);
        BuiltInRegistries.ITEM.bindTags(Map.of());
        try {
            smelter = loaded(saved);
            assertEquals(260, smelter.fluidHandler(Direction.WEST).getFluidInTank(0).getAmount());
        } finally {
            bindTags();
        }
    }

    @Test
    void metalThatLosesItsTagInTheFurnaceCanStillBeDrained() {
        load(4);
        run(90, recipe(new ItemStack(Items.GOLD_INGOT, 4), ItemStack.EMPTY), null);
        BuiltInRegistries.ITEM.bindTags(Map.of());
        try {
            assertEquals(360, smelter.fluidHandler(Direction.WEST).drain(1000, FluidAction.EXECUTE).getAmount());
        } finally {
            bindTags();
        }
    }

    @Test
    void liquidMetalSurvivesSaving() {
        load(4);
        run(100, recipe(new ItemStack(Items.GOLD_INGOT, 4), ItemStack.EMPTY), null);
        smelter = loaded(smelter.saveWithoutMetadata(REGISTRIES));
        run(99, Optional.empty(), null);
        assertTrue(output(SmelterBlockEntity.RESULT_SLOT).isEmpty());
        run(1, Optional.empty(), null);
        assertOutput(SmelterBlockEntity.RESULT_SLOT, Items.GOLD_INGOT, 4);
    }

    @Test
    void moltenCopperAndTinMakeBronze() {
        SmelterRecipe bronze = new SmelterRecipe(Station.CRUCIBLE, SizedIngredient.of(Items.COPPER_INGOT, 3),
                Optional.of(SizedFluidIngredient.of(molten("copper"), 270)),
                Optional.of(SizedIngredient.of(Items.CLAY_BALL, 1)), new ItemStack(Items.BRICK, 4), ItemStack.EMPTY,
                200, StarRule.NONE);
        assertEquals(List.of(false, true), bronze.variants().stream().map(way -> way.primary().ingredient().isEmpty())
                .toList());
        assertEquals(List.of(false, true), bronze.variants().stream().map(way -> way.primaryMolten().isPresent())
                .toList());
        SmelterRecipe shaft = new SmelterRecipe(Station.SHAFT_FURNACE, bronze.primary(), bronze.primaryMolten(),
                bronze.secondary(), bronze.result(), bronze.byproduct(), 200, StarRule.NONE);
        assertEquals(List.of(false), shaft.variants().stream().map(way -> way.primaryMolten().isPresent()).toList());
        ItemStack tin = new ItemStack(Items.CLAY_BALL);
        assertTrue(bronze.matches(copper(270, tin), null));
        assertTrue(!bronze.matches(copper(260, tin), null) && !bronze.matches(copper(270, ItemStack.EMPTY), null));
        CompoundTag tag = smelter.saveWithoutMetadata(REGISTRIES);
        CompoundTag fluid = new CompoundTag();
        fluid.put("Fluid", new FluidStack(molten("copper"), 360).save(REGISTRIES));
        tag.put("Molten", fluid);
        smelter = loaded(tag);
        smelter.inventory().setStackInSlot(SmelterBlockEntity.SECONDARY_SLOT, tin);
        for (int tick = 0; tick < 80; tick++) {
            smelter.advance(Optional.of(bronze), null);
        }
        IFluidHandler top = smelter.fluidHandler(Direction.UP);
        assertNotNull(top);
        assertEquals(90, top.getFluidInTank(0).getAmount());
        assertTrue(top.drain(90, FluidAction.SIMULATE).isEmpty());
        assertTrue(output(SmelterBlockEntity.SECONDARY_SLOT).isEmpty());
        run(120, Optional.empty(), null);
        assertOutput(SmelterBlockEntity.RESULT_SLOT, Items.BRICK, 4);
    }

    private static SmelterInput copper(int amount, ItemStack tin) {
        return new SmelterInput(Station.CRUCIBLE, ItemStack.EMPTY, tin, new FluidStack(molten("copper"), amount),
                false);
    }
}
