package de.wirezat.realisticores.ironformation;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.indicator.Plumes;
import de.wirezat.realisticores.kimberlite.Kimberlite;
import de.wirezat.realisticores.kimberlite.KimberliteParams;
import de.wirezat.realisticores.worldgen.CratonMask;

/** Holds the shared iron formation objects and rebuilds them after a config change. */
public final class IronFormation {
    private static volatile State state;

    private IronFormation() {
    }

    private record State(IronFormationParams params, FormationGenerator generator, IronFormationCarver carver,
            Plumes<TrailPoint> plumes) {
    }

    /**
     * Gives the shared objects, building them from the config on first use.
     *
     * @return the current state
     */
    private static State state() {
        State current = state;
        if (current == null) {
            IronFormationParams params = IronFormationConfig.params();
            KimberliteParams.CratonParams craton = Kimberlite.params().craton();
            FormationGenerator generator = new FormationGenerator(params,
                    new CratonMask(craton.wavelength(), craton.threshold()));
            current = new State(params, generator, new IronFormationCarver(params, generator,
                    OreConfig.resolved().minerals(IronFormationDeposit.ID)),
                    new Plumes<>(params.plume(), params.cellSize(), generator::trailPointsNear));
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
    public static IronFormationParams params() {
        return state().params();
    }

    /**
     * Gives the formation generator.
     *
     * @return the generator
     */
    public static FormationGenerator generator() {
        return state().generator();
    }

    /**
     * Gives the trails of the formations.
     *
     * @return the trail cache
     */
    public static Plumes<TrailPoint> plumes() {
        return state().plumes();
    }

    /**
     * Gives the carver.
     *
     * @return the carver
     */
    public static IronFormationCarver carver() {
        return state().carver();
    }
}
