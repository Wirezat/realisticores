package de.wirezat.realisticores.book;

import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.client.book.BookClient;
import java.util.function.Supplier;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The notes of each player, the events that fill them and the packets that show them. */
public final class ModBook {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, RealisticOres.MOD_ID);

    public static final Supplier<AttachmentType<FieldNotes>> NOTES = ATTACHMENTS.register("field_notes",
            () -> AttachmentType.builder(() -> FieldNotes.EMPTY).serialize(FieldNotes.CODEC).copyOnDeath().build());

    private ModBook() {
    }

    /**
     * Registers the notes, their events and their packets.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, BookEvents::onBreak);
        NeoForge.EVENT_BUS.addListener(BookEvents::onLogin);
        NeoForge.EVENT_BUS.addListener(BookEvents::onLogout);
        NeoForge.EVENT_BUS.addListener(BookEvents::onTick);
        modBus.addListener(ModBook::registerPayloads);
    }

    /**
     * Registers what client and server tell each other about the book.
     *
     * @param event the payload registration event
     */
    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(BookPayload.TYPE, BookPayload.STREAM_CODEC,
                (payload, context) -> BookClient.receive(payload));
        registrar.playToClient(MapVerdictsPayload.TYPE, MapVerdictsPayload.STREAM_CODEC,
                (payload, context) -> BookClient.receive(payload));
        registrar.playToServer(PasteMapPayload.TYPE, PasteMapPayload.STREAM_CODEC, (payload, context) ->
                MapPasting.paste((ServerPlayer) context.player(), payload.slot(), payload.page()));
        registrar.playToServer(JudgeMapsPayload.TYPE, JudgeMapsPayload.STREAM_CODEC, (payload, context) ->
                context.reply(new MapVerdictsPayload(payload.page(),
                        MapPasting.judgeAll((ServerPlayer) context.player(), payload.page()))));
    }
}
