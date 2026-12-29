package de.wirezat.realisticores.ore;

import java.util.List;

/**
 * A kind of ore deposit, e.g. the kimberlite pipe.
 *
 * @param id deposit id
 * @param minerals ores the deposit can contain
 * @param indicators indicator minerals the deposit sheds; the first is the lead indicator, which rates trails; empty
 *     for none
 * @param rocks ids of the rocks and soils the deposit is made of besides its ores
 */
public record Deposit(String id, List<Mineral> minerals, List<Indicator> indicators, List<String> rocks) {
    /**
     * Creates a deposit without rocks of its own.
     *
     * @param id deposit id
     * @param minerals ores the deposit can contain
     * @param indicators indicator minerals the deposit sheds
     */
    public Deposit(String id, List<Mineral> minerals, List<Indicator> indicators) {
        this(id, minerals, indicators, List.of());
    }
}
