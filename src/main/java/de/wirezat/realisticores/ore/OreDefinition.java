package de.wirezat.realisticores.ore;

import java.util.List;
import java.util.function.Predicate;

/**
 * One ore this mod can place.
 *
 * @param id ore id used in the config, e.g. {@code peridot}
 * @param block id of the block placed for this ore unless the config overrides it
 * @param tags ids of the block tags whose natural ores this ore replaces, e.g. {@code c:ores/chalcopyrite} and
 *     {@code c:ores/copper}
 * @param xpMin least experience dropped when the ore block is mined
 * @param xpMax most experience dropped when the ore block is mined
 * @param requires ids of the mods of which one must be loaded for the ore to generate; empty for always
 * @param suppresses ids of blocks whose natural generation this ore replaces, for blocks that carry no tag; empty for
 *     none
 */
public record OreDefinition(String id, String block, List<String> tags, int xpMin, int xpMax,
        List<String> requires, List<String> suppresses) {
    /**
     * Tells whether the ore can generate with the loaded mods.
     *
     * @param modLoaded tells whether a mod id is loaded
     * @return true if the ore needs no mod or one of its mods is loaded
     */
    public boolean available(Predicate<String> modLoaded) {
        return requires.isEmpty() || requires.stream().anyMatch(modLoaded);
    }
}
