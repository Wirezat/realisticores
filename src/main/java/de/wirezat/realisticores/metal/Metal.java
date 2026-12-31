package de.wirezat.realisticores.metal;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ModItems;
import java.util.Locale;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/** A metal with its ingot, nugget and storage block. */
public enum Metal {
    TIN, BRONZE, STEEL, LEAD, SILVER, ANTIMONY, ZINC, NICKEL, COBALT, MANGANESE("_flakes", "_chip"), TUNGSTEN,
    CHROMIUM("_chunk", "_fragment"), MOLYBDENUM, TITANIUM, ALUMINUM, PLATINUM, OSMIUM, IRIDIUM, URANIUM, ZIRCONIUM,
    LITHIUM, VANADIUM, ARSENIC("_chunk", "_fragment"), PALLADIUM, CERIUM, THORIUM, ADAMANTITE, AQUARIUM,
    BANGLUM, CARMOT, ORICHALCUM, PROMETHEUM, QUADRILLUM, RUNITE, TRUESILVER;

    private final String ingotSuffix;
    private final String nuggetSuffix;

    /** Creates a metal cast as ingots and nuggets. */
    Metal() {
        this("_ingot", "_nugget");
    }

    /**
     * Creates a metal whose pieces have other names.
     *
     * @param ingotSuffix appended to the id for the ingot-sized piece, such as {@code _chunk}
     * @param nuggetSuffix appended to the id for the nugget-sized piece, such as {@code _fragment}
     */
    Metal(String ingotSuffix, String nuggetSuffix) {
        this.ingotSuffix = ingotSuffix;
        this.nuggetSuffix = nuggetSuffix;
    }

    /**
     * Gives the id the metal's items and block are named after.
     *
     * @return lower case name such as {@code tin}
     */
    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * Gives the name of the metal in the common tags.
     *
     * @return tag name such as {@code tin}, the id except for truesilver, which counts as mythril
     */
    public String tag() {
        return this == TRUESILVER ? "mythril" : id();
    }

    /**
     * Gives the id of the ingot, or of the chunk or flakes for metals not cast as ingots.
     *
     * @return item id such as {@code tin_ingot} or {@code arsenic_chunk}
     */
    public String ingotId() {
        return id() + ingotSuffix;
    }

    /**
     * Gives the id of the nugget, or of the fragment or chip for metals not cast as ingots.
     *
     * @return item id such as {@code tin_nugget} or {@code manganese_chip}
     */
    public String nuggetId() {
        return id() + nuggetSuffix;
    }

    /**
     * Gives the ingot.
     *
     * @return the registered item {@link #ingotId()}
     */
    public DeferredItem<Item> ingot() {
        return ModItems.METAL_INGOTS.get(this);
    }

    /**
     * Gives the nugget, a ninth of an ingot.
     *
     * @return the registered item {@link #nuggetId()}
     */
    public DeferredItem<Item> nugget() {
        return ModItems.METAL_NUGGETS.get(this);
    }

    /**
     * Gives the storage block, nine ingots.
     *
     * @return the registered block {@code <id>_block}
     */
    public DeferredBlock<Block> block() {
        return ModBlocks.METAL_BLOCKS.get(this);
    }
}
