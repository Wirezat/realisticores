package de.wirezat.realisticores.evaporite;

/** Zones of an evaporite basin, named as in {@code deposits/evaporite_basin.json}. */
public enum Zone {
    CARBONATE,
    SULFATE,
    SALT,
    POTASH,
    DOME_SALT,
    DOME_POTASH,
    CAP_ANHYDRITE,
    CAP_GYPSUM,
    CAP_CALCITE,
    BLACK_SHALE,
    EMERALD_VEIN,
    VEIN_HALO;

    /**
     * Tells whether the zone is the salt of a dome.
     *
     * @return true for dome salt and its potash streaks
     */
    public boolean domeSalt() {
        return this == DOME_SALT || this == DOME_POTASH;
    }
}
