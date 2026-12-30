package de.wirezat.realisticores.book;

import de.wirezat.realisticores.RealisticOres;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Asks the server which carried maps can be glued into the field book.
 *
 * @param page number of the open page, 0 without one
 */
public record JudgeMapsPayload(int page) implements CustomPacketPayload {
    public static final Type<JudgeMapsPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "judge_maps"));
    public static final StreamCodec<ByteBuf, JudgeMapsPayload> STREAM_CODEC =
            ByteBufCodecs.VAR_INT.map(JudgeMapsPayload::new, JudgeMapsPayload::page);

    @Override
    public Type<JudgeMapsPayload> type() {
        return TYPE;
    }
}
