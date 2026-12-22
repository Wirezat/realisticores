package de.wirezat.realisticores.config;

import static org.junit.jupiter.api.Assertions.assertEquals;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.beachplacer.BeachPlacerConfig;
import de.wirezat.realisticores.beachplacer.BeachPlacerParams;
import de.wirezat.realisticores.bogiron.BogIronConfig;
import de.wirezat.realisticores.bogiron.BogIronParams;
import de.wirezat.realisticores.coal.CoalConfig;
import de.wirezat.realisticores.coal.CoalParams;
import de.wirezat.realisticores.evaporite.EvaporiteConfig;
import de.wirezat.realisticores.evaporite.EvaporiteParams;
import de.wirezat.realisticores.greisen.GreisenConfig;
import de.wirezat.realisticores.greisen.GreisenParams;
import de.wirezat.realisticores.impact.ImpactConfig;
import de.wirezat.realisticores.impact.ImpactParams;
import de.wirezat.realisticores.ironformation.IronFormationConfig;
import de.wirezat.realisticores.ironformation.IronFormationParams;
import de.wirezat.realisticores.kimberlite.KimberliteConfig;
import de.wirezat.realisticores.kimberlite.KimberliteParams;
import de.wirezat.realisticores.laterite.LateriteConfig;
import de.wirezat.realisticores.laterite.LateriteParams;
import de.wirezat.realisticores.ley.LeyConfig;
import de.wirezat.realisticores.ley.LeyParams;
import de.wirezat.realisticores.mafic.MaficConfig;
import de.wirezat.realisticores.mafic.MaficParams;
import de.wirezat.realisticores.ophiolite.OphioliteConfig;
import de.wirezat.realisticores.ophiolite.OphioliteParams;
import de.wirezat.realisticores.porphyry.PorphyryConfig;
import de.wirezat.realisticores.porphyry.PorphyryParams;
import de.wirezat.realisticores.saltpan.SaltPanConfig;
import de.wirezat.realisticores.saltpan.SaltPanParams;
import de.wirezat.realisticores.veins.VeinConfig;
import de.wirezat.realisticores.veins.VeinParams;
import de.wirezat.realisticores.worldgen.IntRange;
import net.neoforged.neoforge.common.ModConfigSpec;
import org.junit.jupiter.api.Test;

class ScaledTest {
    @Test
    void defaultSettingsKeepEveryDefault() {
        assertEquals(BeachPlacerParams.defaults(), BeachPlacerConfig.params());
        assertEquals(BogIronParams.defaults(), BogIronConfig.params());
        assertEquals(CoalParams.defaults().sanitized(), CoalConfig.params());
        assertEquals(EvaporiteParams.defaults(), EvaporiteConfig.params());
        assertEquals(GreisenParams.defaults(), GreisenConfig.params());
        assertEquals(ImpactParams.defaults(), ImpactConfig.params());
        assertEquals(IronFormationParams.defaults(), IronFormationConfig.params());
        assertEquals(KimberliteParams.defaults().sanitized(), KimberliteConfig.params());
        assertEquals(LateriteParams.defaults(), LateriteConfig.params());
        assertEquals(LeyParams.defaults(), LeyConfig.params());
        assertEquals(MaficParams.defaults(), MaficConfig.params());
        assertEquals(OphioliteParams.defaults(), OphioliteConfig.params());
        assertEquals(PorphyryParams.defaults(), PorphyryConfig.params());
        assertEquals(SaltPanParams.defaults(), SaltPanConfig.params());
        assertEquals(VeinParams.defaults(), VeinConfig.params());
    }

    @Test
    void sizeWidensTheDepositAndMultipliesItsInnerPartsButKeepsThicknesses() {
        ModConfigSpec.DoubleValue size = OreConfig.SPEC.getValues().get("deposits.evaporite_basin.size");
        size.set(2.0);
        try {
            EvaporiteParams base = EvaporiteParams.defaults();
            EvaporiteParams sized = EvaporiteConfig.params();
            assertEquals(new IntRange(base.basin().radius().min() * 2, base.basin().radius().max() * 2),
                    sized.basin().radius());
            assertEquals(new IntRange(base.domes().count().min() * 4, base.domes().count().max() * 4),
                    sized.domes().count());
            assertEquals(base.layers(), sized.layers());
            assertEquals(base.cells(), sized.cells());
        } finally {
            size.set(1.0);
        }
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
