package de.wirezat.realisticores.casting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.registries.BaseMappedRegistry;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import org.junit.jupiter.api.Test;

class MoltenMetalsTest {
    private static final MoltenMetal FOREIGN = TestMetals.FOREIGN;
    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private static Map.Entry<TagKey<Item>, List<Holder<Item>>> tag(String path, Item item) {
        return Map.entry(TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path)),
                List.of(BuiltInRegistries.ITEM.wrapAsHolder(item)));
    }

    private static Basin foreign(int amount) {
        Basin basin = new Basin();
        basin.fill(new FluidStack(Fluids.WATER, amount), false);
        return basin;
    }

    @Test
    void aLiquidOfAnotherModIsCast() {
        Cast cast = new Cast(Mold.INGOT);
        Basin basin = foreign(90);
        while (!cast.isFinished()) {
            assertTrue(cast.tick(basin, false) > 0);
        }
        assertTrue(ItemStack.matches(new ItemStack(Items.NETHER_BRICK), cast.extract(1, false)));
    }

    @Test
    void moldsLeaveAMetalWithoutTheirItemAlone() {
        assertEquals(0, new Cast(Mold.NUGGET).tick(foreign(1000), false));
        assertEquals(0, new Cast(Mold.BLOCK).tick(foreign(1000), false));
        assertEquals(List.of(Mold.INGOT, Mold.BUCKET), MoldRecipe.all().stream()
                .filter(recipe -> recipe.metal().tag().equals(FOREIGN.tag())).map(MoldRecipe::mold).toList());
    }

    @Test
    void itemsOfAFormTheMetalDoesNotNameStaySolid() {
        BuiltInRegistries.ITEM.bindTags(Map.ofEntries(tag("ingots/test_foreign", Items.NETHER_BRICK),
                tag("nuggets/test_foreign", Items.FLINT), tag("storage_blocks/test_foreign", Items.NETHER_BRICKS)));
        assertEquals(90, Melt.of(new ItemStack(Items.NETHER_BRICK)).orElseThrow().amount());
        assertTrue(Melt.of(new ItemStack(Items.FLINT)).isEmpty());
        assertTrue(Melt.of(new ItemStack(Items.NETHER_BRICKS)).isEmpty());
    }

    private static MoltenMetal made(String id, Fluid liquid, Item ingot) {
        return new MoltenMetal(id, "test_brass", () -> new CastItems(Items.FLINT, ingot, Items.STONE), () -> liquid);
    }

    private static void withSteel(Runnable check) {
        TestMetals.withTags(Map.of("molten_steel", List.of(Fluids.LAVA, Fluids.FLOWING_LAVA)), check);
    }

    private static MoltenMetal metal(String tag) {
        return MoltenMetals.all().stream().filter(metal -> metal.tag().equals(tag)).findFirst().orElseThrow();
    }

    private static boolean isMetal(String tag) {
        return MoltenMetals.all().stream().anyMatch(metal -> metal.tag().equals(tag));
    }

    @Test
    void twoModsMayMakeTheSameMetalInAnyOrder() {
        MoltenMetal lava = made("a", Fluids.LAVA, Items.BRICK);
        MoltenMetal water = made("b", Fluids.WATER, Items.NETHER_BRICK);
        for (List<MoltenMetal> order : List.of(List.of(lava, water), List.of(water, lava))) {
            List<MoltenMetal> found = MoltenMetals.find(order);
            assertEquals(1, found.size());
            assertEquals(List.of(Fluids.LAVA, Fluids.WATER), found.getFirst().liquids());
            assertEquals(Items.BRICK, found.getFirst().castItems().ingot());
        }
    }

    @Test
    void aMadeMetalWithoutIngotIsLeftOut() {
        assertTrue(MoltenMetals.find(List.of(made("a", Fluids.LAVA, Items.AIR))).isEmpty());
    }

    @Test
    void steelOfAnotherModBecomesOursInTheTundish() {
        withSteel(() -> {
            Fluid ours = metal("steel").source().get();
            assertEquals(List.of(ours, Fluids.LAVA), metal("steel").liquids());
            Basin basin = new Basin();
            assertEquals(100, basin.fill(new FluidStack(Fluids.LAVA, 100), false));
            assertTrue(basin.holds(new FluidStack(Fluids.LAVA, 1)));
            assertEquals(50, Basin.pour(List.of(basin), new FluidStack(Fluids.LAVA, 50), false));
            assertFalse(basin.isClogged());
            assertTrue(FluidStack.matches(new FluidStack(ours, 150), basin.metal()));
        });
    }

    @Test
    void savedSteelOfAnotherModBecomesOurs() {
        Basin saved = new Basin();
        TestMetals.withTags(Map.of(), () -> saved.fill(new FluidStack(Fluids.LAVA, 90), false));
        CompoundTag tag = new CompoundTag();
        saved.save(tag, REGISTRIES);
        withSteel(() -> {
            Basin loaded = new Basin();
            loaded.load(tag, REGISTRIES);
            assertEquals(metal("steel").source().get(), loaded.metal().getFluid());
        });
    }

    @Test
    void tagsAloneMakeAMetal() {
        BuiltInRegistries.ITEM.bindTags(Map.of(tag("ingots/test_tin", Items.BRICK).getKey(),
                Stream.of(Items.NETHER_BRICK, Items.BRICK).map(BuiltInRegistries.ITEM::wrapAsHolder)
                        .<Holder<Item>>map(item -> item).toList()));
        TestMetals.withTags(Map.of("molten_test_slag", List.of(Fluids.LAVA)), () -> assertFalse(isMetal("test_slag")));
        TestMetals.withTags(Map.of("molten_test_tin", List.of(Fluids.LAVA)), () -> {
            CastItems items = metal("test_tin").castItems();
            assertEquals(new CastItems(Optional.empty(), Items.BRICK, Optional.empty()), items);
            assertEquals(90, Melt.of(new ItemStack(Items.NETHER_BRICK)).orElseThrow().amount());
        });
    }

    @Test
    @SuppressWarnings("unchecked")
    void aDataPackNamesOtherItems() throws ReflectiveOperationException {
        CastItems named = new CastItems(Items.FLINT, Items.BRICK, Items.STONE);
        Field field = BaseMappedRegistry.class.getDeclaredField("dataMaps");
        field.setAccessible(true);
        var dataMaps = (Map<DataMapType<Fluid, ?>, Map<ResourceKey<Fluid>, ?>>) field.get(BuiltInRegistries.FLUID);
        withSteel(() -> {
            dataMaps.put(ModCasting.CAST_ITEMS, Map.of(Fluids.LAVA.builtInRegistryHolder().key(), named));
            try {
                assertEquals(named, metal("steel").castItems());
            } finally {
                dataMaps.remove(ModCasting.CAST_ITEMS);
            }
        });
    }

    @Test
    void aLiquidOfTwoMetalsBelongsToTheFirst() {
        BuiltInRegistries.ITEM.bindTags(Map.ofEntries(tag("ingots/test_tin", Items.BRICK),
                tag("ingots/test_zinc", Items.NETHER_BRICK)));
        TestMetals.withTags(Map.of("molten_test_zinc", List.of(Fluids.LAVA), "molten_test_tin", List.of(Fluids.LAVA),
                "molten_test_slag", List.of(Fluids.LAVA)), () -> {
            assertEquals("test_tin", MoltenMetals.of(Fluids.LAVA).orElseThrow().tag());
            assertFalse(isMetal("test_zinc"));
        });
    }

    @Test
    void netheriteMeltsIfAModMakesItsLiquid() {
        BuiltInRegistries.ITEM.bindTags(Map.ofEntries(tag("ingots/netherite", Items.NETHERITE_INGOT)));
        assertFalse(isMetal("netherite"));
        TestMetals.withTags(Map.of("molten_netherite", List.of(Fluids.LAVA)),
                () -> assertEquals(Items.NETHERITE_INGOT, metal("netherite").castItems().ingot()));
    }

    @Test
    void someMetalsAlwaysStaySolid() {
        List<String> solid = List.of("tungsten", "unobtainium");
        BuiltInRegistries.ITEM.bindTags(solid.stream().map(name -> tag("ingots/" + name, Items.BRICK))
                .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
        solid.forEach(name -> TestMetals.withTags(Map.of("molten_" + name, List.of(Fluids.LAVA)),
                () -> assertFalse(isMetal(name), name)));
    }
}
