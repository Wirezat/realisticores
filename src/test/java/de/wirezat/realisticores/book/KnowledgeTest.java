package de.wirezat.realisticores.book;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.indicator.Grains;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.world.level.saveddata.maps.MapId;
import org.junit.jupiter.api.Test;

class KnowledgeTest {
    private static final Site A = new Site(0, 0, 0, 0, false);
    private static final Site B = new Site(5000, 0, 5000, 0, false);
    private static final Site C = new Site(0, 5000, 0, 5000, false);
    private static final Visibility WORLD = new Visibility(
            Set.of("kimberlite_pipe", "ophiolite", "granite_greisen"), Map.of(),
            Map.of("kimberlite_pipe", Set.of("pyrope", "chromite"), "ophiolite", Set.of("chromite"),
                    "granite_greisen", Set.of("cassiterite")));

    private static Wash wash(int x, String grain) {
        return new Wash(new BlockPos(x, 63, 0), new Grains(Map.of(grain, 40)), Optional.empty());
    }

    private static Optional<String> home(FieldNotes notes, int page) {
        return new Knowledge(notes, WORLD).home(notes.page(page).orElseThrow());
    }

    @Test
    void aPageStaysUnknownUntilItsKindWasFound() {
        FieldNotes notes = FieldNotes.EMPTY.washed("granite_greisen", A, wash(1, "cassiterite"));
        assertEquals(Optional.empty(), home(notes, 1));
        assertTrue(new Knowledge(notes, WORLD).hinted("granite_greisen"));
        assertEquals(Optional.of("granite_greisen"), home(notes.found("granite_greisen", A, BlockPos.ZERO), 1));
    }

    @Test
    void aKnownKindClaimsOnlyUnambiguousGrains() {
        FieldNotes notes = FieldNotes.EMPTY.found("kimberlite_pipe", A, BlockPos.ZERO)
                .washed("kimberlite_pipe", B, wash(1, "chromite")).washed("kimberlite_pipe", C, wash(2, "pyrope"));
        assertEquals(Optional.empty(), home(notes, 2));
        assertEquals(Optional.of("kimberlite_pipe"), home(notes, 3));
    }

    @Test
    void aSurveyMapNamesItsDeposit() {
        FieldNotes notes = FieldNotes.EMPTY.withPage("ophiolite", A)
                .pasted(1, new PastedMap(new MapId(1), 0, 0, 3, Optional.of(new PastedMap.Mark(false, 0, 0)),
                        DataComponentPatch.EMPTY));
        assertEquals(Optional.of("ophiolite"), home(notes, 1));
        assertTrue(new Knowledge(notes, WORLD).hinted("ophiolite"));
    }

    @Test
    void findsStayAfterTheirDepositIsSwitchedOff() {
        FieldNotes notes = FieldNotes.EMPTY.found("salt_pan", A, BlockPos.ZERO);
        assertEquals(Optional.of("salt_pan"), home(notes, 1));
    }
}
