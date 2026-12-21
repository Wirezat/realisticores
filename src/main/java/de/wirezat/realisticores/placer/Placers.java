package de.wirezat.realisticores.placer;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.RealisticOres;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.registries.DeferredBlock;

/** The placer blocks: which heavy mineral and which host each one holds. */
public final class Placers {
    public static final TagKey<Block> TAG = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "placers"));

    private static final List<Entry> ENTRIES = List.of(
            new Entry("gold", Blocks.GRAVEL, ModBlocks.GOLD_PLACER_GRAVEL),
            new Entry("gold", Blocks.SAND, ModBlocks.GOLD_PLACER_SAND),
            new Entry("ilmenite", Blocks.GRAVEL, ModBlocks.ILMENITE_PLACER_GRAVEL),
            new Entry("ilmenite", Blocks.SAND, ModBlocks.ILMENITE_PLACER_SAND),
            new Entry("diamond", Blocks.GRAVEL, ModBlocks.DIAMOND_PLACER_GRAVEL),
            new Entry("diamond", Blocks.SAND, ModBlocks.DIAMOND_PLACER_SAND),
            new Entry("magnetite", Blocks.GRAVEL, ModBlocks.MAGNETITE_PLACER_GRAVEL),
            new Entry("magnetite", Blocks.SAND, ModBlocks.MAGNETITE_PLACER_SAND),
            new Entry("cassiterite", Blocks.GRAVEL, ModBlocks.CASSITERITE_PLACER_GRAVEL),
            new Entry("cassiterite", Blocks.SAND, ModBlocks.CASSITERITE_PLACER_SAND),
            new Entry("topaz", Blocks.GRAVEL, ModBlocks.TOPAZ_PLACER_GRAVEL),
            new Entry("topaz", Blocks.SAND, ModBlocks.TOPAZ_PLACER_SAND),
            new Entry("heavy_mineral", Blocks.SAND, ModBlocks.HEAVY_MINERAL_SAND));

    private Placers() {
    }

    /**
     * One placer block.
     *
     * @param mineral indicator id of its heavy mineral
     * @param host gravel or sand it forms in and drops without Silk Touch
     * @param block the placer block
     */
    private record Entry(String mineral, Block host, DeferredBlock<? extends Block> block) {
    }

    /**
     * Gives every placer block.
     *
     * @return the placer blocks
     */
    public static List<DeferredBlock<? extends Block>> all() {
        return ENTRIES.stream().<DeferredBlock<? extends Block>>map(Entry::block).toList();
    }

    /**
     * Tells whether a mineral has placer blocks.
     *
     * @param mineral indicator id
     * @return true if it forms a placer in gravel or sand
     */
    public static boolean forms(String mineral) {
        return ENTRIES.stream().anyMatch(entry -> entry.mineral().equals(mineral));
    }

    /**
     * Finds the placer of a mineral in a host.
     *
     * @param mineral indicator id
     * @param host gravel or sand
     * @return the placer block, empty if the mineral forms none in that host
     */
    public static Optional<Block> of(String mineral, Block host) {
        return ENTRIES.stream().filter(entry -> entry.mineral().equals(mineral) && entry.host() == host)
                .<Block>map(entry -> entry.block().get()).findFirst();
    }

    /**
     * Gives the heavy mineral of a placer block.
     *
     * @param block any block
     * @return indicator id of its mineral, empty if the block is no placer
     */
    public static Optional<String> mineral(Block block) {
        return entry(block).map(Entry::mineral);
    }

    /**
     * Gives the host of a placer block.
     *
     * @param block any block
     * @return gravel or sand, empty if the block is no placer
     */
    public static Optional<Block> host(Block block) {
        return entry(block).map(Entry::host);
    }

    /**
     * Finds the entry of a placer block.
     *
     * @param block any block
     * @return its entry, empty if the block is no placer
     */
    private static Optional<Entry> entry(Block block) {
        return ENTRIES.stream().filter(entry -> entry.block().get() == block).findFirst();
    }
}
