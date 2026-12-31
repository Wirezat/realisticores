package de.wirezat.realisticores.smelter;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.Test;

class NetherStarTest {
    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private final SmelterBlockEntity forge = forge();

    private static SmelterBlockEntity forge() {
        return new SmelterBlockEntity(BlockPos.ZERO, ModBlocks.PHLEGETHON_FORGE.get().defaultBlockState());
    }

    private static SmelterBlockEntity loaded(CompoundTag tag) {
        SmelterBlockEntity smelter = forge();
        smelter.loadWithComponents(tag, REGISTRIES);
        return smelter;
    }

    @Test
    void starGoesInOnceAndStays() {
        ItemStack rest = forge.star().insertItem(0, new ItemStack(Items.NETHER_STAR, 3), false);
        assertEquals(2, rest.getCount());
        assertTrue(forge.hasStar());
        assertTrue(forge.star().extractItem(0, 1, false).isEmpty());
        assertTrue(forge.hasStar());
    }

    @Test
    void onlyTheForgeTakesAStar() {
        SmelterBlockEntity crucible =
                new SmelterBlockEntity(BlockPos.ZERO, ModBlocks.CRUCIBLE.get().defaultBlockState());
        assertFalse(crucible.star().isItemValid(0, new ItemStack(Items.NETHER_STAR)));
        assertFalse(forge.star().isItemValid(0, new ItemStack(Items.DIAMOND)));
    }

    @Test
    void savesTheStarAndLoadsOldSmelters() {
        forge.inventory().setStackInSlot(SmelterBlockEntity.PRIMARY_SLOT, new ItemStack(Items.RAW_GOLD, 7));
        CompoundTag old = forge.saveWithoutMetadata(REGISTRIES);
        assertFalse(old.contains("NetherStar"));
        forge.star().insertItem(0, new ItemStack(Items.NETHER_STAR), false);
        CompoundTag now = forge.saveWithoutMetadata(REGISTRIES);

        assertFalse(loaded(old).hasStar());
        assertEquals(7, loaded(old).inventory().getStackInSlot(SmelterBlockEntity.PRIMARY_SLOT).getCount());
        assertTrue(loaded(now).hasStar());
    }
}
