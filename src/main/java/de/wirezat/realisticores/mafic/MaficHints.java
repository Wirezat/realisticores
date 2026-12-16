package de.wirezat.realisticores.mafic;

import de.wirezat.realisticores.worldgen.NoiseRank;
import de.wirezat.realisticores.worldgen.SplitMix64;
import java.util.Optional;

/** Chooses what the soil of a column shows of the intrusion below; pure, without world access. */
public final class MaficHints {
    private static final long GOSSAN_SALT = 0x4D4146474F53L;
    private static final long RIB_SALT = 0x4D4146524942L;
    private static final long PIECE_SALT = 0x4D4146504945L;
    private static final double GOSSAN_WAVELENGTH = 5.0;
    private static final double RIB_WAVELENGTH = 16.0;
    private static final double RIB_STRETCH = 4.0;
    private static final int[][] SIDES = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};

    private final MaficParams params;
    private final IntrusionShape shape;
    private final boolean chromitite;
    private final boolean magnetitite;

    /** What the soil of a column shows. */
    public enum Hint {
        NONE, GOSSAN, RIB, CHROMITITE_PIECES, MAGNETITITE_PIECES
    }

    /**
     * Creates the hint rule.
     *
     * @param params generation settings
     * @param shape shape rule of the intrusions
     * @param chromitite true while the chromitite ore is switched on
     * @param magnetitite true while the magnetitite ore is switched on
     */
    public MaficHints(MaficParams params, IntrusionShape shape, boolean chromitite, boolean magnetitite) {
        this.params = params;
        this.shape = shape;
        this.chromitite = chromitite;
        this.magnetitite = magnetitite;
    }

    /**
     * Chooses the hint of a column.
     *
     * @param intrusion the intrusion
     * @param x world X
     * @param rockY Y of the highest rock block of the column
     * @param z world Z
     * @return gossan over the sulfide, else a rib over gabbro, norite and chromitite, else pieces near an ore layer
     */
    public Hint hint(Intrusion intrusion, int x, int rockY, int z) {
        Optional<IntrusionShape.Column> found = shape.column(intrusion, x, z);
        if (found.isEmpty()) {
            return Hint.NONE;
        }
        Hint soil = soil(intrusion, found.get(), x, rockY, z);
        if (soil != Hint.NONE || SplitMix64.unit(SplitMix64.hash(intrusion.site().salt() ^ PIECE_SALT, x, z))
                >= params.surface().pieceShare()) {
            return soil;
        }
        Hint here = pieces(intrusion, x, rockY, z);
        for (int d = 1; here == Hint.NONE && d <= params.surface().pieceReach(); d++) {
            for (int i = 0; here == Hint.NONE && i < SIDES.length; i++) {
                here = pieces(intrusion, x + SIDES[i][0] * d, rockY, z + SIDES[i][1] * d);
            }
        }
        return here;
    }

    /**
     * Chooses what replaces the soil of a column.
     *
     * @param intrusion the intrusion
     * @param column the column of the intrusion
     * @param x world X
     * @param rockY Y of the highest rock block of the column
     * @param z world Z
     * @return gossan over the sulfide, else a rib over gabbro, norite and chromitite, else none
     */
    public Hint soil(Intrusion intrusion, IntrusionShape.Column column, int x, int rockY, int z) {
        MaficParams.SurfaceParams s = params.surface();
        Site site = intrusion.site();
        double floor = rockY - column.floorY();
        if (rockY < column.roofY() && floor > -s.gossanReach()
                && floor < shape.sulfideTop(intrusion) + s.gossanReach()
                && NoiseRank.rank(site.salt() ^ GOSSAN_SALT, x, z, GOSSAN_WAVELENGTH) < s.gossanShare()) {
            return Hint.GOSSAN;
        }
        Zone zone = shape.zone(intrusion, column, rockY);
        double dx = x - site.x();
        double dz = z - site.z();
        if ((zone == Zone.GABBRO || zone == Zone.NORITE || zone == Zone.CHROMITITE)
                && NoiseRank.rank(site.salt() ^ RIB_SALT, Math.hypot(dx, dz) * RIB_STRETCH,
                        Math.atan2(dz, dx) * site.radius(), RIB_WAVELENGTH) < s.ribShare()) {
            return Hint.RIB;
        }
        return Hint.NONE;
    }

    /**
     * Names the pieces an ore layer sheds at a block.
     *
     * @param intrusion the intrusion
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return pieces of the ore layer at the block, none beside the layers or while its ore is off
     */
    private Hint pieces(Intrusion intrusion, int x, int y, int z) {
        Zone zone = shape.column(intrusion, x, z).map(column -> shape.zone(intrusion, column, y)).orElse(Zone.HOST);
        if (zone == Zone.CHROMITITE && chromitite) {
            return Hint.CHROMITITE_PIECES;
        }
        return zone == Zone.MAGNETITITE && magnetitite ? Hint.MAGNETITITE_PIECES : Hint.NONE;
    }
}
