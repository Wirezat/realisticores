package de.wirezat.realisticores.book;

import de.wirezat.realisticores.RealisticOres;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * Asks the server to glue a map into the field book.
 *
 * @param slot inventory slot of the map
 * @param page number of the open page, 0 without one
 */
public record PasteMapPayload(int slot, int page) implements CustomPacketPayload {
    public static final Type<PasteMapPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "paste_map"));
    public static final StreamCodec<ByteBuf, PasteMapPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, PasteMapPayload::slot, ByteBufCodecs.VAR_INT, PasteMapPayload::page,
            PasteMapPayload::new);

    @Override
    public Type<PasteMapPayload> type() {
        return TYPE;
    }
}
