package de.wirezat.realisticores.survey;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.indicator.Plume;
import java.util.HashSet;
import java.util.List;
import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

class SearchRingTest {
    @Test
    void targetLiesInsideTheRingButNeverAtItsCentre() {
        Plume.Spot target = new Plume.Spot(-5003, 12345);
        RandomSource random = RandomSource.create(1);
        for (int i = 0; i < 1000; i++) {
            Plume.Spot centre = SearchRing.centre(target, random, spot -> true);
            double distance = Math.hypot(centre.x() - target.x(), centre.z() - target.z());
            assertTrue(distance >= 84 && distance <= 192);
        }
    }

    @Test
    void ringCentreAvoidsWater() {
        Plume.Spot centre = SearchRing.centre(new Plume.Spot(0, 0), RandomSource.create(1), spot -> spot.x() > 0);
        assertTrue(centre.x() > 0);
    }

    @Test
    void dotsLieOnTheRing() {
        Plume.Spot centre = new Plume.Spot(-5003, 12345);
        List<Plume.Spot> dots = SearchRing.dots(centre);
        assertEquals(32, new HashSet<>(dots).size());
        for (Plume.Spot dot : dots) {
            assertEquals(240.0, Math.hypot(dot.x() - centre.x(), dot.z() - centre.z()), 0.01);
        }
    }
}
