package de.wirezat.realisticores.placer;

import static org.junit.jupiter.api.Assertions.assertTrue;

import de.wirezat.realisticores.indicator.PlumePath;
import de.wirezat.realisticores.veins.District;
import de.wirezat.realisticores.veins.OreVeins;
import de.wirezat.realisticores.veins.VeinParams;
import java.util.List;
import java.util.Set;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.block.Blocks;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class PlacerFeatureTest {
    @BeforeAll
    static void bootstrap() {
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void barrenDistrictOffersNoGrainWithoutAPlacerBlock() {
        District barren = new District(0, 0, 80, 60, 0.0, 0.15, 1L);
        PlumePath<District> path = new PlumePath<>(barren, new double[] {0.0, 1500.0}, new double[] {0.0, 0.0},
                new double[] {0.0, 1500.0}, 1.0);
        PlacerTrail trail = PlacerTrail.of(OreVeins.ID, path, VeinParams.defaults().plume());
        for (int x = 0; x <= 1500; x += 10) {
            for (PlacerSite.Chance chance : PlacerFeature.chances(List.of(trail), deposit -> Set.of(), x, 0,
                    PlacerParams.defaults())) {
                assertTrue(Placers.of(chance.indicator(), Blocks.GRAVEL).isPresent(), chance.indicator() + " at " + x);
            }
        }
    }
}
