package de.wirezat.realisticores.laterite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ophiolite.Massif;
import de.wirezat.realisticores.ophiolite.MassifGenerator;
import de.wirezat.realisticores.ophiolite.OphioliteParams;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;

class LateriteLocateTest {
    private static final long SEED = 21L;
    private static final LateriteParams PARAMS = LateriteParams.defaults();

    private static LateriteCarver carver() {
        return new LateriteCarver(PARAMS, List.of(new ActiveMineral("bauxite", List.of("BAUXITE"), 0.5, false,
                "realisticores:bauxite_ore", true, Map.of())), new Plateau(PARAMS.plateau()), null);
    }

    private static Optional<BlockPos> nickel(Massif m, int half) {
        int cx = Math.round(m.x() / 8f) * 8;
        int cz = Math.round(m.z() / 8f) * 8;
        TerrainProbe probe = TestBiomes.probe(63, (x, z) -> Math.abs(x - cx) <= half && Math.abs(z - cz) <= half
                ? 90 : 40, (x, z) -> Biomes.SAVANNA);
        MassifGenerator generator = new MassifGenerator(OphioliteParams.defaults());
        return LateriteLocate.nickel(carver(), generator, SEED, probe, cx, cz, 300);
    }

    @Test
    void nickelLateriteNeedsAPlateauOverTheMassif() {
        TerrainProbe low = TestBiomes.probe(63, (x, z) -> 40, (x, z) -> Biomes.SAVANNA);
        Massif m = new MassifGenerator(OphioliteParams.defaults()).nearest(SEED, low, 0, 0, 20000).orElseThrow();
        assertTrue(nickel(m, 4).isEmpty(), "no flat grid point");
        assertEquals(new BlockPos(m.x(), 0, m.z()), nickel(m, 8).orElseThrow(), "one flat grid point, 9 samples");
    }

    @Test
    void lateriteLocateHitsABauxiteLens() {
        TerrainProbe probe = TestBiomes.probe(63, (x, z) -> 90, (x, z) -> Biomes.SAVANNA);
        LateriteCarver carver = carver();
        BlockPos found = LateriteLocate.bauxite(carver, SEED, probe, 0, 0, 4096).orElseThrow();
        Column column = carver.column(SEED, probe, found.getX(), found.getZ(), 90, false);
        assertTrue(column.factor() > 0.0);
        assertTrue(carver.field().profile(SEED, found.getX(), found.getZ(), column).orElseThrow().lens());
    }
}
