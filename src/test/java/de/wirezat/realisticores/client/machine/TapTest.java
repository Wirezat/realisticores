package de.wirezat.realisticores.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.wirezat.realisticores.machine.MachineRun;
import de.wirezat.realisticores.smelter.SmelterMenu.MoltenPlace;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class TapTest {
    @BeforeAll
    static void bindTags() {
        BuiltInRegistries.ITEM.bindTags(Map.of(
                TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/gold")),
                List.of(BuiltInRegistries.ITEM.wrapAsHolder(Items.GOLD_INGOT))));
    }

    private static MachineRun run(Item result) {
        return new MachineRun(MachineRun.State.RUNNING, 0, 80, result, Items.AIR, Items.AIR, 0);
    }

    @Test
    void aMetalThatStaysSolidNeverRunsOut() {
        for (Tap tap : Tap.values()) {
            assertEquals(0.9F, tap.point(run(Items.GOLD_INGOT), 0.9F));
            assertEquals(1, tap.point(run(Items.GOLD_INGOT).cooling(0, 120), 0));
            float held = tap.point(run(Items.NETHERITE_INGOT), 0.9F);
            assertEquals(0, tap.arrived(MoltenPlace.RESULT, held));
            assertEquals(0, tap.arrived(MoltenPlace.BYPRODUCT, held));
        }
    }
}
