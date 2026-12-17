package de.wirezat.realisticores.worldgen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.data.registries.VanillaRegistries;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.NoiseGeneratorSettings;
import net.minecraft.world.level.levelgen.RandomState;
import org.junit.jupiter.api.Test;

class LevelTerrainProbeTest {
    private static TerrainProbe probe(long seed) {
        HolderLookup.Provider lookup = VanillaRegistries.createLookup();
        NoiseGeneratorSettings settings = lookup.lookupOrThrow(Registries.NOISE_SETTINGS)
                .getOrThrow(NoiseGeneratorSettings.OVERWORLD).value();
        RandomState random = RandomState.create(settings, lookup.lookupOrThrow(Registries.NOISE), seed);
        return new LevelTerrainProbe(null, LevelHeightAccessor.create(-64, 384), random);
    }

    @Test
    void roughHeightDoesNotDependOnTheOrderOfQueries() {
        TerrainProbe probe = probe(1L);
        int first = probe.roughHeight(100, 200);
        probe.roughHeight(101, 200);
        probe.roughHeight(-5000, 7000);
        assertEquals(first, probe.roughHeight(100, 200));
        assertEquals(first, probe(1L).roughHeight(100, 200));
    }
}
