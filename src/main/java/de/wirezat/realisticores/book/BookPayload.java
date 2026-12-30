package de.wirezat.realisticores.book;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.RealisticOres;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * Sends a player the content of their field book.
 *
 * @param view the content
 * @param open true to open the book, false to refresh an open one
 */
public record BookPayload(BookView view, boolean open) implements CustomPacketPayload {
    public static final Type<BookPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "book"));
    public static final StreamCodec<ByteBuf, BookPayload> STREAM_CODEC = StreamCodec.composite(BookView.STREAM_CODEC,
            BookPayload::view, ByteBufCodecs.BOOL, BookPayload::open, BookPayload::new);

    @Override
    public Type<BookPayload> type() {
        return TYPE;
    }

    /**
     * Sends a player their glued maps and their notes as the server config lets them see them.
     *
     * @param player the player
     * @param open true to open the book, false to refresh an open one
     */
    public static void send(ServerPlayer player, boolean open) {
        FieldNotes notes = player.getData(ModBook.NOTES);
        MapPasting.send(player, notes);
        BookView view = BookView.of(notes, Visibility.of(OreConfig.resolved()));
        PacketDistributor.sendToPlayer(player, new BookPayload(view, open));
    }
}
