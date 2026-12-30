package de.wirezat.realisticores.book;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.book.MapPasting.Verdict;
import io.netty.buffer.ByteBuf;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ByIdMap;

/**
 * Tells a player which carried maps can be glued into the field book.
 *
 * @param page number of the page the verdicts hold for, 0 without one
 * @param verdicts verdicts by inventory slot
 */
public record MapVerdictsPayload(int page, Map<Integer, Verdict> verdicts) implements CustomPacketPayload {
    public static final Type<MapVerdictsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "map_verdicts"));
    private static final StreamCodec<ByteBuf, Verdict> VERDICT = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Verdict::ordinal, Verdict.values(), ByIdMap.OutOfBoundsStrategy.ZERO), Verdict::ordinal);
    public static final StreamCodec<ByteBuf, MapVerdictsPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, MapVerdictsPayload::page,
            ByteBufCodecs.map(HashMap::new, ByteBufCodecs.VAR_INT, VERDICT), MapVerdictsPayload::verdicts,
            MapVerdictsPayload::new);

    @Override
    public Type<MapVerdictsPayload> type() {
        return TYPE;
    }
}
