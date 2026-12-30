package de.wirezat.realisticores.book;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.impact.ImpactCrater;
import de.wirezat.realisticores.ley.LeyLineDeposit;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.Indicator;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * What can be found in this world.
 *
 * @param deposits ids of the deposits that form
 * @param ores ids of the ores each deposit places, by deposit id
 * @param grains ids of the indicators each deposit sheds, by deposit id
 */
public record Visibility(Set<String> deposits, Map<String, Set<String>> ores, Map<String, Set<String>> grains) {
    static final StreamCodec<ByteBuf, Set<String>> IDS =
            ByteBufCodecs.STRING_UTF8.apply(ByteBufCodecs.list()).map(Set::copyOf, List::copyOf);
    private static final StreamCodec<ByteBuf, Map<String, Set<String>>> IDS_BY_DEPOSIT =
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.STRING_UTF8, IDS);
    public static final StreamCodec<ByteBuf, Visibility> STREAM_CODEC = StreamCodec.composite(IDS,
            Visibility::deposits, IDS_BY_DEPOSIT, Visibility::ores, IDS_BY_DEPOSIT, Visibility::grains,
            Visibility::new);

    /**
     * Reads what the config leaves switched on.
     *
     * @param resolved the resolved config
     * @return the deposits with their ores and grains, without ley lines while the craters are off
     */
    public static Visibility of(OreConfig.Resolved resolved) {
        Set<String> deposits = resolved.active().stream()
                .filter(id -> !id.equals(LeyLineDeposit.ID) || resolved.active(ImpactCrater.ID))
                .collect(Collectors.toUnmodifiableSet());
        Map<String, Set<String>> ores = new HashMap<>();
        Map<String, Set<String>> grains = new HashMap<>();
        for (String id : deposits) {
            ores.put(id, resolved.minerals(id).stream().filter(ActiveMineral::enabled).filter(Visibility::placed)
                    .map(ActiveMineral::ore).collect(Collectors.toUnmodifiableSet()));
            Set<String> off = resolved.indicatorsOff(id);
            grains.put(id, OreConfig.registry().deposits().get(id).indicators().stream().map(Indicator::id)
                    .filter(indicator -> !off.contains(indicator)).collect(Collectors.toUnmodifiableSet()));
        }
        return new Visibility(deposits, Map.copyOf(ores), Map.copyOf(grains));
    }

    /**
     * Tells whether an ore can be found.
     *
     * @param ore ore id
     * @return true if any deposit places it
     */
    public boolean ore(String ore) {
        return ores.values().stream().anyMatch(placed -> placed.contains(ore));
    }

    /**
     * Tells whether any block of a mineral is in the game.
     *
     * @param mineral the mineral
     * @return false if the mod of its blocks is missing
     */
    private static boolean placed(ActiveMineral mineral) {
        return mineral.zones().stream().map(mineral::blockFor).anyMatch(block -> BlockIds.block(block).isPresent());
    }
}
