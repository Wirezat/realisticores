package de.wirezat.realisticores.mafic;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.indicator.Plumes;
import de.wirezat.realisticores.kimberlite.Kimberlite;
import de.wirezat.realisticores.kimberlite.KimberliteParams;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.worldgen.CratonMask;
import java.util.List;
import java.util.function.Predicate;

/** Holds the shared mafic intrusion objects and rebuilds them after a config change. */
public final class MaficIntrusions {
    private static volatile State state;

    private MaficIntrusions() {
    }

    private record State(MaficParams params, IntrusionGenerator generator, MaficHints hints, MaficCarver carver,
            Plumes<Site> plumes) {
    }

    /**
     * Gives the shared objects, building them from the config on first use.
     *
     * @return the current state
     */
    private static State state() {
        State current = state;
        if (current == null) {
            MaficParams params = MaficConfig.params();
            KimberliteParams.CratonParams craton = Kimberlite.params().craton();
            IntrusionGenerator generator = new IntrusionGenerator(params,
                    new CratonMask(craton.wavelength(), craton.threshold()));
            IntrusionShape shape = new IntrusionShape(params);
            List<ActiveMineral> minerals = OreConfig.resolved().minerals(MaficIntrusion.ID);
            Predicate<String> on = ore -> minerals.stream().anyMatch(m -> m.ore().equals(ore) && m.enabled());
            MaficHints hints = new MaficHints(params, shape, on.test("intrusion_chromite"),
                    on.test("titanomagnetite"));
            current = new State(params, generator, hints, new MaficCarver(params, generator, shape, hints, minerals),
                    new Plumes<>(params.plume(), params.cells().cellSize(), generator::sitesNear));
            state = current;
        }
        return current;
    }

    /** Drops the shared objects so the next use rebuilds them from the config. */
    public static void invalidate() {
        state = null;
    }

    /**
     * Gives the current settings.
     *
     * @return the settings
     */
    public static MaficParams params() {
        return state().params();
    }

    /**
     * Gives the intrusion generator.
     *
     * @return the generator
     */
    public static IntrusionGenerator generator() {
        return state().generator();
    }

    /**
     * Gives the hint rule of the soil.
     *
     * @return the hint rule
     */
    public static MaficHints hints() {
        return state().hints();
    }

    /**
     * Gives the carver.
     *
     * @return the carver
     */
    public static MaficCarver carver() {
        return state().carver();
    }

    /**
     * Gives the trails of the intrusions.
     *
     * @return the trail cache
     */
    public static Plumes<Site> plumes() {
        return state().plumes();
    }
}
