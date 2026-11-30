package de.wirezat.realisticores.ore;

import java.util.Optional;

/**
 * How an indicator mineral concentrates in placers: gravel and sand where its trail meets water or a slope break.
 *
 * @param share chance of a placer block at a trap at the full density of the mineral, 0 to 1
 * @param minYield fewest items of the indicator a washed placer block gives
 * @param maxYield most items of the indicator a washed placer block gives
 * @param ore ore switch of the deposit that turns the placer off with it, empty if none
 */
public record Placer(double share, int minYield, int maxYield, Optional<String> ore) {
}
