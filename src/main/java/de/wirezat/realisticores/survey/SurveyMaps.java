package de.wirezat.realisticores.survey;

import de.wirezat.realisticores.ModItems;
import de.wirezat.realisticores.beachplacer.BeachPlacer;
import de.wirezat.realisticores.coal.CoalBasin;
import de.wirezat.realisticores.evaporite.EvaporiteBasin;
import de.wirezat.realisticores.greisen.GraniteGreisen;
import de.wirezat.realisticores.impact.ImpactCrater;
import de.wirezat.realisticores.ironformation.IronFormationDeposit;
import de.wirezat.realisticores.kimberlite.KimberlitePipe;
import de.wirezat.realisticores.laterite.Laterite;
import de.wirezat.realisticores.ley.LeyLineDeposit;
import de.wirezat.realisticores.mafic.MaficIntrusion;
import de.wirezat.realisticores.ophiolite.Ophiolite;
import de.wirezat.realisticores.porphyry.PorphyryCopper;
import de.wirezat.realisticores.saltpan.SaltPan;
import de.wirezat.realisticores.veins.OreVeins;
import java.util.List;
import net.neoforged.neoforge.registries.DeferredItem;

/** The survey map of every deposit that has one. */
public final class SurveyMaps {
    public static final List<Entry> ALL = List.of(
            new Entry(KimberlitePipe.ID, ModItems.KIMBERLITE_MAP),
            new Entry(PorphyryCopper.ID, ModItems.PORPHYRY_MAP),
            new Entry(IronFormationDeposit.ID, ModItems.IRON_FORMATION_MAP),
            new Entry(GraniteGreisen.ID, ModItems.GRANITE_GREISEN_MAP),
            new Entry(Ophiolite.ID, ModItems.OPHIOLITE_MAP),
            new Entry(MaficIntrusion.ID, ModItems.MAFIC_INTRUSION_MAP),
            new Entry(ImpactCrater.ID, ModItems.IMPACT_CRATER_MAP),
            new Entry(OreVeins.ID, ModItems.ORE_VEINS_MAP),
            new Entry(BeachPlacer.ID, ModItems.BEACH_PLACER_MAP),
            new Entry(CoalBasin.ID, ModItems.COAL_BASIN_MAP),
            new Entry(EvaporiteBasin.ID, ModItems.EVAPORITE_BASIN_MAP),
            new Entry(Laterite.ID, ModItems.LATERITE_MAP),
            new Entry(LeyLineDeposit.ID, ModItems.LEY_LINE_MAP),
            new Entry(SaltPan.ID, ModItems.SALT_PAN_MAP));

    private SurveyMaps() {
    }

    /**
     * The map of one deposit.
     *
     * @param depositId id of the deposit
     * @param item the empty map
     */
    public record Entry(String depositId, DeferredItem<TrailMapItem> item) {
    }
}
