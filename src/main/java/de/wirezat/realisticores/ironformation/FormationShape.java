package de.wirezat.realisticores.ironformation;

import de.wirezat.realisticores.worldgen.Fault;
import de.wirezat.realisticores.worldgen.ValueNoise;
import de.wirezat.realisticores.worldgen.VeinBody;
import java.util.Optional;

/** Decides which part of an iron formation a block lies in; pure, without world access. */
public final class FormationShape {
    private static final double PINCH_WAVELENGTH = 24.0;
    private static final long PINCH_SALT = 0x50494E4348L;

    private FormationShape() {
    }

    /**
     * The layers of a formation in one block column.
     *
     * @param along distance from the belt centre along strike
     * @param downDip distance from the strike line in dip direction
     * @param ironTop Y of the top of the iron layer
     * @param vertical vertical blocks per block of layer thickness, thinned towards the ends and the depth
     * @param capDepth depth below the ground down to which the layers are rich ore
     */
    public record Column(double along, double downDip, double ironTop, double vertical, double capDepth) {
        /**
         * Gives the bottom of the footwall.
         *
         * @param formation the formation
         * @return lowest Y of the quartzite
         */
        double footwallBottom(Formation formation) {
            return ironTop - (formation.iron() + formation.footwall()) * vertical;
        }

        /**
         * Gives the top of the hanging wall.
         *
         * @param formation the formation
         * @return highest Y of the black shale on top
         */
        double hangingTop(Formation formation) {
            return ironTop + (formation.manganese() + formation.hanging()) * vertical;
        }
    }

    /**
     * Places the layers of a formation in a column.
     *
     * @param formation the formation
     * @param params formation settings
     * @param x world X
     * @param z world Z
     * @param seed world seed
     * @return the layers, empty beyond the ends of the belt and below its pinch-out
     */
    public static Optional<Column> column(Formation formation, IronFormationParams params, int x, int z, long seed) {
        double dx = x - formation.x();
        double dz = z - formation.z();
        double cos = Math.cos(formation.strike());
        double sin = Math.sin(formation.strike());
        double along = dx * cos + dz * sin;
        double downDip = -dx * sin + dz * cos;
        double ironTop = formation.topY() - downDip * Math.tan(formation.dip()) + offset(formation, dx, dz);
        double bottom = params.pinchOutY() + VeinBody.FRAY
                * ValueNoise.sample2(seed ^ formation.salt() ^ PINCH_SALT, along, 0.0, PINCH_WAVELENGTH);
        double ramp = params.pinchOutRamp() * (formation.iron() + formation.footwall()) / Math.cos(formation.dip());
        double thin = taper(Math.abs(along) / formation.length(), params.taper())
                * Math.max(0.0, Math.min(1.0, (ironTop - bottom) / ramp));
        if (thin <= 0.0) {
            return Optional.empty();
        }
        double capDepth = params.capDepth()
                + params.capNoise() * ValueNoise.sample2(seed ^ formation.salt(), x, z, params.capWavelength());
        return Optional.of(new Column(along, downDip, ironTop, thin / Math.cos(formation.dip()), capDepth));
    }

    /**
     * Gives the zone of a block in a column.
     *
     * @param formation the formation
     * @param params formation settings
     * @param column the layers of the column
     * @param y world Y
     * @param groundY Y of the ground surface of the column
     * @return the zone; HOST above the ground and outside the layers
     */
    public static Zone zoneAt(Formation formation, IronFormationParams params, Column column, int y, int groundY) {
        if (y > groundY) {
            return Zone.HOST;
        }
        double ironTop = column.ironTop();
        double ironBottom = ironTop - formation.iron() * column.vertical();
        double manganeseTop = ironTop + formation.manganese() * column.vertical();
        boolean cap = groundY - y <= column.capDepth();
        if (y >= ironBottom && y < ironTop) {
            return cap ? Zone.CAP : Zone.TACONITE;
        }
        if (y >= ironTop && y < manganeseTop) {
            return cap ? Zone.MANGANESE_CAP : Zone.MANGANESE;
        }
        if (y >= manganeseTop && y < column.hangingTop(formation)) {
            return Zone.HANGING;
        }
        if (y < ironBottom && y >= column.footwallBottom(formation)) {
            return Zone.FOOTWALL;
        }
        return Zone.HOST;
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
     * @return the zone; HOST above the ground, beyond the ends and outside the layers
     */
    public static Zone zoneAt(Formation formation, IronFormationParams params, int x, int y, int z, int groundY,
            long seed) {
        return column(formation, params, x, z, seed).map(c -> zoneAt(formation, params, c, y, groundY))
                .orElse(Zone.HOST);
    }

    /**
     * Gives the height of the top of the iron layer, without the thinning at the ends and toward the depth.
     *
     * @param formation the formation
     * @param along distance from the belt centre along strike
     * @param downDip distance from the strike line in dip direction
     * @return Y of the iron top
     */
    public static double ironTop(Formation formation, double along, double downDip) {
        double cos = Math.cos(formation.strike());
        double sin = Math.sin(formation.strike());
        double dx = along * cos - downDip * sin;
        double dz = along * sin + downDip * cos;
        return formation.topY() - downDip * Math.tan(formation.dip()) + offset(formation, dx, dz);
    }

    /**
     * Sums the shifts of all faults a position lies beyond.
     *
     * @param formation the formation
     * @param dx X relative to the belt centre
     * @param dz Z relative to the belt centre
     * @return vertical shift in blocks
     */
    private static double offset(Formation formation, double dx, double dz) {
        double shift = 0.0;
        for (Fault fault : formation.faults()) {
            if (fault.side(dx, dz) > 0.0) {
                shift += fault.offset();
            }
        }
        return shift;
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
