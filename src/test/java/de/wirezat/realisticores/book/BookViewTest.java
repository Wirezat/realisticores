package de.wirezat.realisticores.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.indicator.Grains;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.level.saveddata.maps.MapId;
import org.junit.jupiter.api.Test;

class BookViewTest {
    private static final Site A = new Site(0, 0, 0, 0, false);
    private static final Visibility WORLD = new Visibility(Set.of("kimberlite_pipe", "granite_greisen"), Map.of(),
            Map.of("kimberlite_pipe", Set.of("pyrope"), "granite_greisen", Set.of("cassiterite")));

    private static Wash wash(int x, String grain) {
        return new Wash(new BlockPos(x, 63, 0), new Grains(Map.of(grain, 40)), Optional.empty());
    }

    @Test
    void anUnknownPageDoesNotNameItsDeposit() {
        BookView view = BookView.of(FieldNotes.EMPTY.washed("granite_greisen", A, wash(1, "cassiterite")), WORLD);
        assertEquals("", view.pages().getFirst().deposit());
    }

    @Test
    void foundThingsStayVisibleWhenSwitchedOff() {
        BookView view = BookView.of(
                FieldNotes.EMPTY.found("salt_pan", A, BlockPos.ZERO).mined(Set.of("salt_crust")), WORLD);
        assertTrue(view.visibility().deposits().contains("salt_pan"));
        assertTrue(view.visibility().ore("salt_crust"));
    }

    @Test
    void aSurveyedPageStaysReachableWhenItsDepositIsSwitchedOff() {
        PastedMap map = new PastedMap(new MapId(1), 0, 0, 0, Optional.of(new PastedMap.Mark(true, 0, 0)),
                DataComponentPatch.EMPTY);
        BookView view = BookView.of(FieldNotes.EMPTY.withPage("salt_pan", A).pasted(1, map), WORLD);
        assertEquals("salt_pan", view.pages().getFirst().deposit());
        assertTrue(view.visibility().deposits().contains("salt_pan"));
    }

    @Test
    void thousandsOfWashesFitIntoOnePacket() {
        FieldNotes notes = FieldNotes.EMPTY;
        for (int i = 0; i < 5000; i++) {
            notes = notes.washed("granite_greisen", A, new Wash(new BlockPos(i, 63, 0),
                    new Grains(Map.of("cassiterite", 40, "topaz", 20, "wolframite", 10)), Optional.empty()));
        }
        ByteBuf buffer = Unpooled.buffer();
        BookView view = BookView.of(notes, WORLD);
        BookView.STREAM_CODEC.encode(buffer, view);
        assertTrue(buffer.readableBytes() < 1 << 20);
        assertEquals(view, BookView.STREAM_CODEC.decode(buffer));
    }
}
