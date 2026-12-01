package de.wirezat.realisticores.laterite;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.ophiolite.Ophiolite;
import de.wirezat.realisticores.ophiolite.Ophiolites;

/** Shared generator objects of the laterite field, rebuilt whenever the config changes. */
public final class Laterites {
    private static volatile LateriteCarver carver;

    private Laterites() {
    }

    /**
     * Returns the shared carver with its field and plateau rules, building it from the config on first use.
     *
     * @return carver for the active parameters, ore selection and ophiolite switch
     */
    public static LateriteCarver carver() {
        LateriteCarver current = carver;
        if (current == null) {
            LateriteParams params = LateriteConfig.params();
            OreConfig.Resolved resolved = OreConfig.resolved();
            LateriteCarver.MassifLookup massifs = resolved.active(Ophiolite.ID)
                    ? (seed, probe, x, z) -> Ophiolites.massifAt(seed, probe, x, z).isPresent() : null;
            current = new LateriteCarver(params, resolved.minerals(Laterite.ID), new Plateau(params.plateau()),
                    massifs);
            carver = current;
        }
        return current;
    }

    /** Drops the cached carver so the next use rebuilds it. */
    public static void invalidate() {
        carver = null;
    }
}
