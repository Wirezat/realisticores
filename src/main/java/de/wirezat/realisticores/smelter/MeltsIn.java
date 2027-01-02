package de.wirezat.realisticores.smelter;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Map;

/**
 * Furnaces that melt the ingots and the equipment of a metal, named by a data pack.
 *
 * @param stations each furnace and whether it takes a nether star; empty if none melts the metal
 */
public record MeltsIn(Map<Station, Boolean> stations) {
    public static final Codec<MeltsIn> CODEC =
            Codec.unboundedMap(Station.CODEC, Codec.BOOL.optionalFieldOf("nether_star", false).codec())
                    .validate(MeltsIn::check).xmap(MeltsIn::new, MeltsIn::stations);

    /**
     * Refuses a nether star in a furnace without a place for it.
     *
     * @param stations each furnace and whether it takes a nether star
     * @return the same map or an error
     */
    private static DataResult<Map<Station, Boolean>> check(Map<Station, Boolean> stations) {
        return stations.entrySet().stream().anyMatch(entry -> entry.getValue() && !entry.getKey().holdsStar())
                ? DataResult.error(() -> "Only the phlegethon forge holds a nether star")
                : DataResult.success(stations);
    }
}
