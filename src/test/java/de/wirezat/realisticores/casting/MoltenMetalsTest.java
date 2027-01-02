package de.wirezat.realisticores.casting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.junit.jupiter.api.Test;

class MoltenMetalsTest {
    private static final MoltenMetal FOREIGN = TestMetals.FOREIGN;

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
    void aLiquidOfAnotherModIsCastAndKeepsItsOwnLook() {
        Cast cast = new Cast(Mold.INGOT);
        Basin basin = foreign(90);
        while (!cast.isFinished()) {
            assertTrue(cast.tick(basin, false) > 0);
        }
        assertTrue(ItemStack.matches(new ItemStack(Items.NETHER_BRICK), cast.extract(1, false)));
        assertFalse(FOREIGN.isMade());
        assertTrue(ModCasting.METALS.stream().allMatch(MoltenMetal::isMade));
        assertFalse(ModCasting.METALS.contains(FOREIGN));
    }

    @Test
    void moldsLeaveAMetalWithoutTheirItemAlone() {
        assertEquals(0, new Cast(Mold.NUGGET).tick(foreign(1000), false));
        assertEquals(0, new Cast(Mold.BLOCK).tick(foreign(1000), false));
        assertEquals(List.of(Mold.INGOT, Mold.BUCKET), MoldRecipe.all().stream()
                .filter(recipe -> recipe.metal() == FOREIGN).map(MoldRecipe::mold).toList());
    }

    @Test
    void metalsAreRefusedTwiceAndAfterTheSetup() {
        assertThrows(IllegalArgumentException.class, () -> MoltenMetals.join(FOREIGN));
        assertThrows(IllegalStateException.class,
                () -> MoltenMetals.add("late", "test_late", FOREIGN.ownItems(), FOREIGN.source()));
    }

    @Test
    void itemsOfAFormTheMetalDoesNotNameStaySolid() {
        BuiltInRegistries.ITEM.bindTags(Map.ofEntries(tag("ingots/test_foreign", Items.NETHER_BRICK),
                tag("nuggets/test_foreign", Items.FLINT), tag("storage_blocks/test_foreign", Items.NETHER_BRICKS)));
        assertEquals(90, Melt.of(new ItemStack(Items.NETHER_BRICK)).orElseThrow().amount());
        assertTrue(Melt.of(new ItemStack(Items.FLINT)).isEmpty());
        assertTrue(Melt.of(new ItemStack(Items.NETHER_BRICKS)).isEmpty());
    }

    @Test
    void aMetalWithoutIngotOrLiquidIsLeftOut() {
        assertTrue(MoltenMetals.exists(FOREIGN));
        assertFalse(MoltenMetals.exists(new MoltenMetal("a", "a", FOREIGN.ownItems(), () -> Fluids.EMPTY)));
        assertFalse(MoltenMetals.exists(new MoltenMetal("b", "b",
                () -> new CastItems(Items.FLINT, Items.AIR, Items.STONE), FOREIGN.source())));
    }
}
