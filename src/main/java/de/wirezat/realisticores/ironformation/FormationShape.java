package de.wirezat.realisticores.ironformation;

import de.wirezat.realisticores.worldgen.Fault;
import de.wirezat.realisticores.worldgen.ValueNoise;

/** Decides which part of an iron formation a block lies in; pure, without world access. */
public final class FormationShape {
    private FormationShape() {
    }

    /**
     * Gives the zone of a block.
     *
     * @param formation the formation
     * @param params formation settings
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @param groundY Y of the ground surface of the column
     * @param seed world seed
     * @return the zone; HOST above the ground, below the bottom, beyond the ends and outside the layers
     */
    public static Zone zoneAt(Formation formation, IronFormationParams params, int x, int y, int z, int groundY,
            long seed) {
        if (y > groundY || y < params.bottomY()) {
            return Zone.HOST;
        }
        double dx = x - formation.x();
        double dz = z - formation.z();
        double cos = Math.cos(formation.strike());
        double sin = Math.sin(formation.strike());
        double along = dx * cos + dz * sin;
        double downDip = -dx * sin + dz * cos;
        double thin = taper(Math.abs(along) / formation.length(), params.taper());
        if (thin <= 0.0) {
            return Zone.HOST;
        }
        double ironTop = formation.topY() - downDip * Math.tan(formation.dip());
        for (Fault fault : formation.faults()) {
            if (fault.side(dx, dz) > 0.0) {
                ironTop += fault.offset();
            }
        }
        double vertical = thin / Math.cos(formation.dip());
        double ironBottom = ironTop - formation.iron() * vertical;
        double manganeseTop = ironTop + formation.manganese() * vertical;
        boolean cap = groundY - y <= params.capDepth()
                + params.capNoise() * ValueNoise.sample2(seed ^ formation.salt(), x, z, params.capWavelength());
        if (y >= ironBottom && y < ironTop) {
            return cap ? Zone.CAP : Zone.TACONITE;
        }
        if (y >= ironTop && y < manganeseTop) {
            return cap ? Zone.MANGANESE_CAP : Zone.MANGANESE;
        }
        if (y >= manganeseTop && y < manganeseTop + formation.hanging() * vertical) {
            return Zone.HANGING;
        }
        if (y < ironBottom && y >= ironBottom - formation.footwall() * vertical) {
            return Zone.FOOTWALL;
        }
        return Zone.HOST;
    }

    /**
     * Thins the layers towards the ends of the belt.
     *
     * @param share distance from the centre along strike as a share of the length
     * @param taper share of the length at each end over which the layers thin out
     * @return factor on the thickness, 1 in the middle, 0 at and beyond the ends
     */
    static double taper(double share, double taper) {
        return Math.max(0.0, Math.min(1.0, (0.5 - share) / taper));
    }
}
