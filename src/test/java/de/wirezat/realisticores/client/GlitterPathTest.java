package de.wirezat.realisticores.client;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.stream.IntStream;
import org.junit.jupiter.api.Test;

class GlitterPathTest {
    @Test
    void glintsRisesAndFadesAtTheSurface() {
        GlitterPath path = new GlitterPath(0.0, 1.0);
        assertEquals(39, path.lifetime());
        assertEquals(List.of(0, 4, 5, 6, 5, 9, 11),
                IntStream.of(0, 9, 10, 13, 22, 33, 38).map(path::frame).boxed().toList());
        assertEquals(0.0, path.height(10), 1e-9);
        assertEquals(0.45, path.height(20), 1e-9);
        assertEquals(1.0, path.height(38), 1e-9);
    }
}
