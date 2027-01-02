package de.wirezat.realisticores.casting;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class CastTest {
    private static final MoltenMetal GOLD =
            ModCasting.METALS.stream().filter(metal -> metal.id().equals("gold")).findFirst().orElseThrow();

    private static Basin gold(int amount) {
        Basin basin = new Basin();
        basin.fill(new Melt(GOLD, amount).liquid(), false);
        return basin;
    }

    private static Cast cast(Mold mold) {
        Cast cast = new Cast(mold);
        cast.insert(new ItemStack(Items.BUCKET), false);
        return cast;
    }

    private static int ticks(Cast cast, Basin basin, boolean water) {
        int ticks = 0;
        while (!cast.isFinished()) {
            cast.tick(basin, water);
            ticks++;
        }
        return ticks;
    }

    @ParameterizedTest
    @CsvSource({"NUGGET, 90, 40, 30", "INGOT, 90, 40, 30", "BLOCK, 810, 360, 270", "BUCKET, 1000, 445, 334"})
    void everyMoldPoursFasterBesideWater(Mold mold, int amount, int dry, int wet) {
        Basin basin = gold(1000);
        Cast cast = cast(mold);
        assertEquals(dry, ticks(cast, basin, false));
        assertEquals(1000 - amount, basin.amount());
        ItemStack made = switch (mold) {
            case NUGGET -> new ItemStack(Items.GOLD_NUGGET, 9);
            case INGOT -> new ItemStack(Items.GOLD_INGOT);
            case BLOCK -> new ItemStack(Items.GOLD_BLOCK);
            case BUCKET -> new ItemStack(GOLD.bucket());
        };
        assertTrue(ItemStack.matches(made, cast.extract(64, false)));
        assertEquals(wet, ticks(cast(mold), gold(1000), true));
    }

    @Test
    void theMetalRunsOutEvenly() {
        Basin basin = gold(90);
        Cast cast = new Cast(Mold.INGOT);
        for (int tick = 0; tick < 20; tick++) {
            cast.tick(basin, false);
        }
        assertEquals(45, basin.amount());
        assertEquals(45, cast.needed());
    }

    @Test
    void aFinishedCastKeepsTheMoldBusyUntilItIsTaken() {
        Basin basin = gold(200);
        Cast cast = new Cast(Mold.INGOT);
        ticks(cast, basin, false);
        assertEquals(0, cast.tick(basin, false));
        assertEquals(110, basin.amount());
        cast.extract(1, false);
        assertEquals(2, cast.tick(basin, false));
    }

    @Test
    void onlyTheNuggetMoldEmptiesTheBasin() {
        Basin basin = gold(137);
        Cast cast = new Cast(Mold.NUGGET);
        ticks(cast, basin, false);
        assertEquals(9, cast.extract(64, false).getCount());
        ticks(cast, basin, false);
        assertEquals(4, cast.extract(64, false).getCount());
        assertEquals(0, basin.amount());
        assertEquals(0, new Cast(Mold.INGOT).tick(gold(89), false));
    }

    @Test
    void theNuggetMoldKeepsARestForItsNextCast() {
        Cast cast = new Cast(Mold.NUGGET);
        ticks(cast, gold(15), false);
        assertEquals(1, cast.extract(64, false).getCount());
        ticks(cast, gold(15), false);
        assertEquals(2, cast.extract(64, false).getCount());
        assertEquals(0, cast.tick(gold(9), false));
    }

    @Test
    void aCastThatWaitsForMetalDoesNotRiseInThePicture() {
        Basin basin = gold(90);
        Cast cast = new Cast(Mold.INGOT);
        cast.tick(basin, false);
        basin.drain(1000, false);
        cast.tick(basin, false);
        float share = cast.share();
        cast.fillUp(false);
        assertEquals(share, cast.share());
        basin.fill(new Melt(GOLD, 90).liquid(), false);
        cast.tick(basin, false);
        cast.fillUp(false);
        assertTrue(cast.share() > share);
    }

    @Test
    void theBucketMoldNeedsABucketAndKeepsItUntilItIsFull() {
        Cast cast = new Cast(Mold.BUCKET);
        assertEquals(0, cast.tick(gold(1000), false));
        assertTrue(cast.insert(new ItemStack(Items.BUCKET, 3), false));
        assertFalse(cast.insert(new ItemStack(Items.BUCKET), false));
        assertTrue(cast.extract(1, false).isEmpty());
        assertFalse(new Cast(Mold.INGOT).insert(new ItemStack(Items.BUCKET), false));
    }

    @Test
    void aSavedCastOfAMetalNobodyKnowsAnyMoreIsLost() {
        CompoundTag tag = new CompoundTag();
        RegistryAccess registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        tag.put("Metal", new FluidStack(Fluids.LAVA, 90).save(registries));
        tag.putInt("Done", 350);
        Cast cast = new Cast(Mold.INGOT);
        cast.load(tag, registries);
        assertTrue(cast.isCasting());
        Basin basin = new Basin();
        basin.fill(new FluidStack(Fluids.LAVA, 500), false);
        assertEquals(0, cast.tick(basin, false));
        assertFalse(cast.isBusy());
    }

    @Test
    void aCastWaitsWhileItsMetalHasNoSuchItem() {
        CompoundTag tag = new CompoundTag();
        RegistryAccess registries = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        tag.put("Metal", TestMetals.water(90).save(registries));
        tag.putInt("Done", 350);
        Cast cast = new Cast(Mold.NUGGET);
        cast.load(tag, registries);
        Basin basin = new Basin();
        basin.fill(TestMetals.water(500), false);
        assertEquals(0, cast.tick(basin, false));
        assertTrue(cast.isCasting() && cast.isStalled());
        assertEquals(500, basin.amount());
    }

    @Test
    void aCastIsLostWithoutItsTundish() {
        Basin basin = gold(180);
        Cast cast = new Cast(Mold.INGOT);
        cast.tick(basin, false);
        cast.tick(null, false);
        assertFalse(cast.isBusy());
        assertEquals(40, ticks(cast, basin, false));
    }
}
