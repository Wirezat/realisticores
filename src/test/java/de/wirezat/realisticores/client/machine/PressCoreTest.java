package de.wirezat.realisticores.client.machine;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import de.wirezat.realisticores.machine.MeltColor;
import java.util.Arrays;
import org.junit.jupiter.api.Test;

class PressCoreTest {
    private static int[] front(float time) {
        int[] picture = new int[MachineSheets.WIDTH * MachineSheets.HEIGHT];
        int[] front = new int[picture.length];
        PressCore.paint(picture, front, time, false, false, MeltColor.DEFAULT, 0);
        return front;
    }

    @Test
    void diamondCoversTheItemsOnlyOnceItHasGrown() {
        assertEquals(0, Arrays.stream(front(0.2F)).filter(color -> color != 0).count());
        int[] grown = front(0.8F);
        for (int y = 23; y <= 32; y++) {
            for (int x = 25; x <= 34; x++) {
                assertNotEquals(0, grown[y * MachineSheets.WIDTH + x]);
            }
        }
    }
}
