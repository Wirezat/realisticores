package de.wirezat.realisticores.ley;

import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;

class StoneCircleTest {
    @Test
    void stonesStandOnTheRing() {
        LeyParams params = LeyParams.defaults();
        for (int i = 0; i < 50; i++) {
            LeyNode node = new LeyNode(i * 1013, -i * 701, i % 2 == 0);
            List<StoneCircle.Stone> stones = StoneCircle.stones(node, 7L, params);
            assertTrue(stones.size() >= 8 && stones.size() <= 13, "count " + stones.size());
            for (StoneCircle.Stone stone : stones) {
                double distance = Math.hypot(stone.x() - node.x(), stone.z() - node.z());
                assertTrue(distance >= 7.0 && distance <= 15.0, "distance " + distance);
                assertTrue(stone.height() >= 2 && stone.height() <= 5, "height " + stone.height());
                assertTrue(stone.size() == 1 || stone.size() == 2, "size " + stone.size());
            }
        }
    }
}
