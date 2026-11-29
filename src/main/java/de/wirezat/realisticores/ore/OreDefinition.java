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
 */
public record OreDefinition(String id, String block, List<String> tags, int xpMin, int xpMax) {
}
