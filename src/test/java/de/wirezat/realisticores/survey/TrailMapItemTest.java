package de.wirezat.realisticores.survey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import net.minecraft.SharedConstants;
import net.minecraft.core.RegistryAccess;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class TrailMapItemTest {
    @ParameterizedTest
    @ValueSource(bytes = {3, 4})
    void mapIsCentredOnTheCrossAndKeepsItsScaleAcrossASave(byte scale) {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
        MapItemSavedData data = TrailMapItem.mapData(-5003, 12345, scale, RegistryAccess.EMPTY);
        assertTrue(Math.abs(data.centerX + 5003) < 1 << scale);
        assertTrue(Math.abs(data.centerZ - 12345) < 1 << scale);
        MapItemSavedData reloaded = MapItemSavedData.load(data.save(new CompoundTag(), RegistryAccess.EMPTY),
                RegistryAccess.EMPTY);
        assertEquals(scale, reloaded.scale);
        assertEquals(data.centerX, reloaded.centerX);
    }
}
