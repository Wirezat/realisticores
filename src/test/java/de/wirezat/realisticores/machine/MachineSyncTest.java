package de.wirezat.realisticores.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.press.CrystalPressBlockEntity;
import de.wirezat.realisticores.smelter.SmelterBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.junit.jupiter.api.Test;

class MachineSyncTest {
    private static final RegistryAccess REGISTRIES =
            RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private final SmelterBlockEntity smelter =
            new SmelterBlockEntity(BlockPos.ZERO, ModBlocks.CRUCIBLE.get().defaultBlockState());
    private final CrystalPressBlockEntity press =
            new CrystalPressBlockEntity(BlockPos.ZERO, ModBlocks.CRYSTAL_PRESS.get().defaultBlockState());

    private static void assertUpdateKeeps(MachineBlockEntity machine, ItemStackHandler inventory) {
        inventory.setStackInSlot(0, new ItemStack(Items.IRON_INGOT, 3));
        machine.handleUpdateTag(machine.getUpdateTag(REGISTRIES), REGISTRIES);
        assertTrue(inventory.getStackInSlot(0).is(Items.IRON_INGOT));
    }

    private static void assertOnlyTheRunIsSent(MachineBlockEntity machine) {
        CompoundTag tag = machine.getUpdateTag(REGISTRIES);
        assertTrue(tag.contains("Run"));
        assertFalse(tag.contains("Inventory"));
    }

    @Test
    void updateKeepsTheInventory() {
        assertUpdateKeeps(smelter, smelter.inventory());
        assertUpdateKeeps(press, press.inventory());
    }

    @Test
    void updateTagHoldsTheRunButNoItems() {
        assertOnlyTheRunIsSent(smelter);
        assertOnlyTheRunIsSent(press);
    }

    @Test
    void lateViewerSeesTheProgressOfNow() {
        for (int progress = 1; progress <= 120; progress++) {
            smelter.report(new MachineRun(MachineRun.State.RUNNING, progress, 200, Items.IRON_INGOT, Items.AIR,
                    Items.AIR, 0));
        }
        smelter.handleUpdateTag(smelter.getUpdateTag(REGISTRIES), REGISTRIES);
        assertEquals(120F, smelter.clock().progress(0, 0F));
    }

    @Test
    void runSurvivesTheTag() {
        MachineRun run = new MachineRun(MachineRun.State.PAUSED, 40, 4800, Items.IRON_INGOT, Items.GOLD_NUGGET,
                Items.DIAMOND, 18).withInputs(Items.RAW_IRON, Items.SAND).withStar(true).withPowered(true);
        assertEquals(run, MachineRun.load(run.save()));
    }
}
