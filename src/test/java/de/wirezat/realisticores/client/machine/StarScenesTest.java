package de.wirezat.realisticores.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.function.DoubleSupplier;
import org.junit.jupiter.api.Test;

class StarScenesTest {
    private static final DoubleSupplier HALF = () -> 0.5;

    @Test
    void bodyAndBonesChangePlacesAtMostThreeTimesASecond() {
        int shown = 0;
        boolean before = false;
        for (int tick = 0; tick < 60; tick++) {
            boolean bones = StarGrateScenes.shock(HALF).at(tick / 20F).xray > 0;
            shown += bones && !before ? 1 : 0;
            before = bones;
        }
        assertTrue(shown > 0 && shown <= 9);
    }

    @Test
    void sootIsShakenOffBeforeASceneEnds() {
        for (StarScene scene : List.of(StarGrateScenes.shock(HALF), StarGrateScenes.disgust(HALF),
                StarRiverScenes.dive(HALF), StarRiverScenes.swim(HALF), StarRiverScenes.bath(HALF),
                StarRiverScenes.clean(HALF))) {
            assertEquals(0, scene.at(scene.time()).soot, 0.01F, scene.mood().name());
        }
    }

    @Test
    void halfOfTheLongScenesEndBeforeFortyPercentOfTheWay() {
        assertEquals(6 + 0.4F * 14, StarMotion.lasting(HALF, 6, 20), 0.01F);
    }
}
