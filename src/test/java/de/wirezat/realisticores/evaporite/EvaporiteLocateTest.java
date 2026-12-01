package de.wirezat.realisticores.evaporite;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.ore.LocateTarget;
import de.wirezat.realisticores.saltpan.SaltPan;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;

class EvaporiteLocateTest {
    private static final long SEED = 3L;

    private static LocateTarget target(String name) {
        return EvaporiteBasin.INSTANCE.locateTargets().stream().filter(t -> t.name().equals(name)).findFirst()
                .orElseThrow();
    }

    @Test
    void emeraldLocateSkipsUnfoldedBasins() {
        TerrainProbe flat = TestBiomes.probe(63, (x, z) -> 70, (x, z) -> Biomes.DESERT);
        assertTrue(target("evaporite_basin").search().nearest(SEED, flat, BlockPos.ZERO, 5000).isPresent());
        assertTrue(target("salt_dome").search().nearest(SEED, flat, BlockPos.ZERO, 5000).isPresent());
        assertEquals(Optional.empty(), target("emerald").search().nearest(SEED, flat, BlockPos.ZERO, 5000));
    }

    @Test
    void saltPanLocateChecksBiomeFirst() {
        AtomicInteger heights = new AtomicInteger();
        TerrainProbe plains = TestBiomes.probe(63, (x, z) -> {
            heights.incrementAndGet();
            return 65;
        }, (x, z) -> Biomes.PLAINS);
        LocateTarget pan = SaltPan.INSTANCE.locateTargets().get(0);
        assertEquals(Optional.empty(), pan.search().nearest(SEED, plains, BlockPos.ZERO, 500));
        assertEquals(0, heights.get());
        TerrainProbe desert = TestBiomes.probe(63, (x, z) -> 65, (x, z) -> Biomes.DESERT);
        assertTrue(pan.search().nearest(SEED, desert, BlockPos.ZERO, 500).isPresent());
    }
}
