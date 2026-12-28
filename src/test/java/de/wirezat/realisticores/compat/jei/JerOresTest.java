package de.wirezat.realisticores.compat.jei;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.OreMatcher;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.Bootstrap;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.Tags;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class JerOresTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        BuiltInRegistries.BLOCK.bindTags(Map.of(
                TagKey.create(Registries.BLOCK, ResourceLocation.parse("c:ores/gold")),
                holders(Blocks.GOLD_ORE, Blocks.DEEPSLATE_GOLD_ORE, Blocks.NETHER_GOLD_ORE),
                Tags.Blocks.ORES_IN_GROUND_NETHERRACK, holders(Blocks.NETHER_GOLD_ORE)));
    }

    private static List<Holder<Block>> holders(Block... blocks) {
        return Arrays.stream(blocks).map(BuiltInRegistries.BLOCK::wrapAsHolder).toList();
    }

    @Test
    void hidesSuppressedVanillaOresButNoNetherOre() {
        List<Block> hidden = JerOres.hidden(new OreMatcher(List.of("#c:ores/gold"), List.of(), List.of()));
        assertTrue(hidden.contains(Blocks.GOLD_ORE));
        assertFalse(hidden.contains(Blocks.NETHER_GOLD_ORE));
        assertFalse(hidden.contains(Blocks.COAL_ORE));
    }

    @Test
    void leavesOutBlocksWithoutItem() {
        assertTrue(JerOres.hidden(new OreMatcher(List.of("minecraft:water"), List.of(), List.of())).isEmpty());
    }
}
