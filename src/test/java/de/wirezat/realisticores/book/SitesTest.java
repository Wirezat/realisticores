package de.wirezat.realisticores.book;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.Deposits;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import de.wirezat.realisticores.worldgen.TestBiomes;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.world.level.biome.Biomes;
import org.junit.jupiter.api.Test;

class SitesTest {
    @Test
    void onlyDepositsWithoutACentreAreLoose() {
        TerrainProbe probe = TestBiomes.probe(63, (x, z) -> 80, (x, z) -> Biomes.PLAINS);
        Set<String> loose = Deposits.ALL.stream()
                .filter(type -> type.site(1L, probe, 10, 20).filter(Site::loose).isPresent())
                .map(DepositType::id).collect(Collectors.toSet());
        assertEquals(Set.of("beach_placer", "bog_iron", "laterite", "salt_pan"), loose);
    }
}
