package de.wirezat.realisticores.ore;

import java.util.Set;

/**
 * The config switches of one deposit.
 *
 * @param enabled true if the deposit generates at all
 * @param ores ids of its ores that are switched on
 */
public record DepositSwitch(boolean enabled, Set<String> ores) {
}
