package de.wirezat.realisticores.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.wirezat.realisticores.beachplacer.BeachPlacerParams;
import de.wirezat.realisticores.bogiron.BogIronParams;
import de.wirezat.realisticores.coal.CoalParams;
import de.wirezat.realisticores.evaporite.EvaporiteParams;
import de.wirezat.realisticores.greisen.GreisenParams;
import de.wirezat.realisticores.ironformation.IronFormationParams;
import de.wirezat.realisticores.kimberlite.KimberliteParams;
import de.wirezat.realisticores.laterite.LateriteParams;
import de.wirezat.realisticores.mafic.MaficParams;
import de.wirezat.realisticores.ophiolite.OphioliteParams;
import de.wirezat.realisticores.porphyry.PorphyryParams;
import de.wirezat.realisticores.saltpan.SaltPanParams;
import de.wirezat.realisticores.veins.VeinParams;
import de.wirezat.realisticores.worldgen.IntRange;
import org.junit.jupiter.api.Test;

class ScaledTest {
    @Test
    void abundanceOneKeepsEveryDefault() {
        assertEquals(CoalParams.defaults(), Scaled.with(CoalParams.defaults(), Scaled.cells(1.0), "basin.cellSize"));
        assertEquals(EvaporiteParams.defaults(),
                Scaled.with(EvaporiteParams.defaults(), Scaled.cells(1.0), "cells.cellSize"));
        assertEquals(GreisenParams.defaults(), Scaled.with(GreisenParams.defaults(), Scaled.cells(1.0), "cellSize"));
        assertEquals(IronFormationParams.defaults(),
                Scaled.with(IronFormationParams.defaults(), Scaled.cells(1.0), "cellSize"));
        assertEquals(KimberliteParams.defaults(),
                Scaled.with(KimberliteParams.defaults(), Scaled.cells(1.0), "field.cellSize"));
        assertEquals(MaficParams.defaults(), Scaled.with(MaficParams.defaults(), Scaled.cells(1.0), "cells.cellSize"));
        assertEquals(OphioliteParams.defaults(),
                Scaled.with(OphioliteParams.defaults(), Scaled.cells(1.0), "cells.cellSize"));
        assertEquals(PorphyryParams.defaults(), Scaled.with(PorphyryParams.defaults(), Scaled.cells(1.0), "cellSize"));
        assertEquals(VeinParams.defaults(), Scaled.with(VeinParams.defaults(), Scaled.cells(1.0), "cellSize"));
        assertEquals(BeachPlacerParams.defaults(),
                Scaled.with(BeachPlacerParams.defaults(), Scaled.shares(1.0), "lens.provinceShare"));
        assertEquals(BogIronParams.defaults(),
                Scaled.with(BogIronParams.defaults(), Scaled.shares(1.0), "crust.share", "lake.share"));
        assertEquals(SaltPanParams.defaults(), Scaled.with(SaltPanParams.defaults(), Scaled.shares(1.0), "share"));
        assertEquals(LateriteParams.defaults(),
                Scaled.with(LateriteParams.defaults(), Scaled.shares(1.0), "plateau.presence"));
    }

    @Test
    void abundanceShrinksCellsByItsRootAndGrowsSharesUpToTheWhole() {
        PorphyryParams fourfold = Scaled.with(PorphyryParams.defaults(), Scaled.cells(4.0), "cellSize");
        assertEquals(Math.round(PorphyryParams.defaults().cellSize() / 2.0), fourfold.cellSize());
        SaltPanParams doubled = Scaled.with(SaltPanParams.defaults(), Scaled.shares(2.0), "share");
        assertEquals(SaltPanParams.defaults().share() * 2.0, doubled.share());
        assertEquals(1.0, Scaled.with(SaltPanParams.defaults(), Scaled.shares(1e6), "share").share());
    }

    @Test
    void rarerDepositsAreSearchedFartherButNeverCloser() {
        assertEquals(60000, Scaled.reach(6000, 0.01));
        assertEquals(6000, Scaled.reach(6000, 4.0));
    }

    @Test
    void rangesScaleAtBothEnds() {
        record Holder(IntRange range) {
        }
        assertEquals(new IntRange(20, 40), Scaled.with(new Holder(new IntRange(10, 20)), v -> v * 2, "range").range());
    }
}
