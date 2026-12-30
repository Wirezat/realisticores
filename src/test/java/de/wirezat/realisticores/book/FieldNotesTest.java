package de.wirezat.realisticores.book;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.wirezat.realisticores.indicator.Grains;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import org.junit.jupiter.api.Test;

class FieldNotesTest {
    private static final Site HILL = new Site(100, 200, 100, 200, false);

    private static Wash wash(int x, String grain) {
        return new Wash(new BlockPos(x, 63, 0), new Grains(Map.of(grain, 40)), Optional.empty());
    }

    @Test
    void washesOfOneSiteShareAPage() {
        FieldNotes notes = FieldNotes.EMPTY.washed("granite_greisen", HILL, wash(1, "cassiterite"))
                .washed("granite_greisen", HILL, wash(2, "topaz"))
                .washed("granite_greisen", new Site(900, 200, 900, 200, false), wash(3, "cassiterite"));
        assertEquals(List.of(1, 2), notes.pages().stream().map(Page::number).toList());
        assertEquals(Set.of("cassiterite", "topaz"), notes.pages().getFirst().grains());
    }

    @Test
    void washingABlockAgainReplacesItsWash() {
        FieldNotes notes = FieldNotes.EMPTY.washed("granite_greisen", HILL, wash(1, "cassiterite"))
                .washed("granite_greisen", HILL, wash(1, "topaz"));
        assertEquals(List.of(wash(1, "topaz")), notes.pages().getFirst().washes());
    }

    @Test
    void eachPipeOfAFieldGetsOneFlag() {
        FieldNotes notes = FieldNotes.EMPTY
                .found("kimberlite_pipe", new Site(0, 0, 50, 0, false), new BlockPos(48, 60, 0))
                .found("kimberlite_pipe", new Site(0, 0, 50, 0, false), new BlockPos(55, 20, 0))
                .found("kimberlite_pipe", new Site(0, 0, 300, 0, false), new BlockPos(301, 60, 0));
        assertEquals(1, notes.pages().size());
        assertEquals(2, notes.pages().getFirst().finds().size());
    }

    @Test
    void looseSitesJoinWithinTheirDistance() {
        FieldNotes notes = FieldNotes.EMPTY.found("bog_iron", new Site(0, 0, 0, 0, true), BlockPos.ZERO)
                .found("bog_iron", new Site(200, 0, 200, 0, true), new BlockPos(200, 60, 0))
                .found("bog_iron", new Site(600, 0, 600, 0, true), new BlockPos(600, 60, 0));
        assertEquals(2, notes.pages().size());
        assertEquals(1, notes.pages().getFirst().finds().size());
    }

    @Test
    void keepsOnlyTheLastBlanks() {
        FieldNotes notes = FieldNotes.EMPTY;
        for (int i = 0; i < 300; i++) {
            notes = notes.washedNothing(new BlockPos(i, 63, 0));
        }
        assertEquals(256, notes.blanks().size());
        assertEquals(299, notes.blanks().getLast().getX());
    }

    @Test
    void survivesASaveWithNamesTheModNoLongerKnows() {
        FieldNotes notes = FieldNotes.EMPTY.washed("removed_deposit", HILL, wash(1, "removed_grain"))
                .mined(Set.of("removed_ore")).withGift();
        Tag saved = FieldNotes.CODEC.encodeStart(NbtOps.INSTANCE, notes).getOrThrow();
        assertEquals(notes, FieldNotes.CODEC.parse(NbtOps.INSTANCE, saved).getOrThrow());
    }
}
