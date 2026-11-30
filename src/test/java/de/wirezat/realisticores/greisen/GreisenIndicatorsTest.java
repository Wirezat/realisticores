package de.wirezat.realisticores.greisen;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.wirezat.realisticores.indicator.GradeTone;
import de.wirezat.realisticores.indicator.PlumeParams;
import de.wirezat.realisticores.indicator.PlumePath;
import de.wirezat.realisticores.placer.PlacerTrail;
import java.util.List;
import org.junit.jupiter.api.Test;

class GreisenIndicatorsTest {
    private static GradeTone tone(double grade) {
        Dome dome = new Dome(0, 0, 80, 100, 60, 35, 12, Stage.SLIGHT, false, 0.0, grade, 1L);
        PlumePath<Dome> path = new PlumePath<>(dome, new double[] {0.0, 32.0}, new double[] {0.0, 0.0},
                new double[] {0.0, 32.0}, 1.0);
        return GreisenIndicators.combine(List.of(path), GreisenParams.defaults().plume(), 5L, 0, 0).tone();
    }

    @Test
    void toneShowsGrade() {
        assertEquals(GradeTone.VIOLET, tone(DomeGrade.RICH));
        assertEquals(GradeTone.RED, tone(DomeGrade.POOR));
        assertEquals(GradeTone.BROWN, tone(DomeGrade.BARREN));
    }

    @Test
    void placersFollowTheGrade() {
        Dome barren = new Dome(0, 0, 80, 100, 60, 35, 12, Stage.SLIGHT, false, 0.0, DomeGrade.BARREN, 1L);
        Dome rich = new Dome(0, 0, 80, 100, 60, 35, 12, Stage.SLIGHT, false, 0.0, DomeGrade.RICH, 1L);
        PlumeParams params = GreisenParams.defaults().plume();
        double poor = PlacerTrail.of("granite_greisen", path(barren), params).density("cassiterite", 10, 0);
        double full = PlacerTrail.of("granite_greisen", path(rich), params).density("cassiterite", 10, 0);
        assertEquals(DomeGrade.BARREN / DomeGrade.RICH, poor / full, 1e-9);
        assertEquals(poor, PlacerTrail.of("granite_greisen", path(barren), params).density("cassiterite", 10, 0));
    }

    private static PlumePath<Dome> path(Dome dome) {
        return new PlumePath<>(dome, new double[] {0.0, 32.0}, new double[] {0.0, 0.0}, new double[] {0.0, 32.0},
                1.0);
    }
}
