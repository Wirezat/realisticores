package de.wirezat.realisticores.ore;

import java.util.List;

/**
 * One ore this mod can place.
 *
 * @param id ore id used in the config, e.g. {@code peridot}
 * @param block id of the block placed for this ore unless the config overrides it
 * @param tags ids of the block tags whose natural ores this ore replaces, e.g. {@code c:ores/chalcopyrite} and
 *     {@code c:ores/copper}
 * @param xpMin least experience dropped when the ore block is mined
 * @param xpMax most experience dropped when the ore block is mined
 * @param fantasy whether the ore is a fantasy ore, twice as common close to a ley line
 * @param suppresses ids of blocks whose natural generation this ore replaces, for blocks that carry no tag; empty for
 *     none
 * @param finds ids of the items found with the ore, in place of what its block drops; empty for the drops
 */
public record OreDefinition(String id, String block, List<String> tags, int xpMin, int xpMax,
        boolean fantasy, List<String> suppresses, List<String> finds) {
    /**
     * Creates an ore that is found as what its block drops.
     *
     * @param id ore id used in the config
     * @param block id of the block placed for this ore
     * @param tags ids of the block tags whose natural ores this ore replaces
     * @param xpMin least experience dropped
     * @param xpMax most experience dropped
     * @param fantasy whether the ore is a fantasy ore
     * @param suppresses ids of blocks whose natural generation this ore replaces
     */
    public OreDefinition(String id, String block, List<String> tags, int xpMin, int xpMax, boolean fantasy,
            List<String> suppresses) {
        this(id, block, tags, xpMin, xpMax, fantasy, suppresses, List.of());
    }
}
