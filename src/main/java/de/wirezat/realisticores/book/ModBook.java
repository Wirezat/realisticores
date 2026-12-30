package de.wirezat.realisticores.book;

import de.wirezat.realisticores.RealisticOres;
import java.util.function.Supplier;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** The notes of each player and the events that fill them. */
public final class ModBook {
    private static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, RealisticOres.MOD_ID);

    public static final Supplier<AttachmentType<FieldNotes>> NOTES = ATTACHMENTS.register("field_notes",
            () -> AttachmentType.builder(() -> FieldNotes.EMPTY).serialize(FieldNotes.CODEC).copyOnDeath().build());

    private ModBook() {
    }

    /**
     * Registers the notes and their events.
     *
     * @param modBus the mod event bus
     */
    public static void register(IEventBus modBus) {
        ATTACHMENTS.register(modBus);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, BookEvents::onBreak);
    }
}
