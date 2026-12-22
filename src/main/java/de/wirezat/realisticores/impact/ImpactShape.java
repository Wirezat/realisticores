package de.wirezat.realisticores.impact;

import de.wirezat.realisticores.worldgen.SplitMix64;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.IntBinaryOperator;

/** Shape of an impact crater: bowl, rim, central peak, lens, meteorite, ejecta rays, strewn field and furrow. */
public final class ImpactShape {
    private static final double DEPTH = 0.2;
    private static final double RIM = 0.04;
    private static final double PEAK_HEIGHT = 0.08;
    private static final double PEAK_RADIUS = 0.12;
    private static final double LENS = 0.08;
    private static final double FURROW_WIDTH = 0.3;
    private static final int FURROW_DEPTH = 3;
    private static final int SHOCK = 8;
    private static final double RIM_OUTER = 1.5;
    private static final double EJECTA_OUTER = 3.0;
    private static final double STREWN_REACH = 3.0;
    private static final int RAYS = 12;
    private static final double RAY_WIDTH = 0.35;
    private static final double OBLIQUE_SHIFT = 0.9;
    private static final int SPLINTER_STEP = 6;
    private static final int SPLINTER_DEPTH = 2;
    private static final double MAX_PIECE = 6.0;

    private ImpactShape() {
    }

    /**
     * A position in the crater's own frame.
     *
     * @param u blocks along the flight direction from the centre
     * @param v blocks across the flight direction
     * @param rho distance from the centre as a share of the rim, stretched along the flight for grazing craters
     */
    private record Frame(double u, double v, double rho) {
    }

    /**
     * One ball of the meteorite in the crater's own frame.
     *
     * @param u blocks along the flight direction from the centre
     * @param v blocks across the flight direction
     * @param y world Y of the ball's centre
     * @param radius radius of the ball in blocks
     */
    record Piece(double u, double v, int y, double radius) {
    }

    /**
     * Gives the rim radius along the flight direction.
     *
     * @param impact the crater
     * @return radius in blocks
     */
    private static double radius(Impact impact) {
        return impact.diameter() / 2.0;
    }

    /**
     * Gives the rim radius across the flight direction, half the length for grazing craters.
     *
     * @param impact the crater
     * @return radius in blocks
     */
    private static double across(Impact impact) {
        return impact.angle() == ImpactAngle.GRAZING ? radius(impact) / 2.0 : radius(impact);
    }

    /**
     * Turns a world offset into the crater's own frame.
     *
     * @param impact the crater
     * @param dx X offset from the centre
     * @param dz Z offset from the centre
     * @return the position along and across the flight with its share of the rim
     */
    private static Frame frame(Impact impact, double dx, double dz) {
        double cos = Math.cos(impact.azimuth());
        double sin = Math.sin(impact.azimuth());
        double u = dx * cos + dz * sin;
        double v = -dx * sin + dz * cos;
        return new Frame(u, v, Math.hypot(u / radius(impact), v / across(impact)));
    }

    /**
     * Gives the rim height in the direction of a position, up to twice as high downrange for oblique craters.
     *
     * @param impact the crater
     * @param f the position
     * @return rim height in blocks above the ground
     */
    private static double rimHeight(Impact impact, Frame f) {
        double height = RIM * impact.diameter();
        if (impact.angle() == ImpactAngle.OBLIQUE && f.rho() > 0.0) {
            height *= 1.0 + Math.max(0.0, f.u() / radius(impact) / f.rho());
        }
        return height;
    }

    /**
     * Gives the length of the furrow on the approach side, beyond the rim.
     *
     * @param impact the crater
     * @return length in blocks, 0 for steep craters
     */
    private static double furrowLength(Impact impact) {
        return switch (impact.angle()) {
            case STEEP -> 0.0;
            case OBLIQUE -> impact.diameter();
            case GRAZING -> 4.0 * impact.diameter();
        };
    }

    /**
     * Tells whether a position lies in the furrow.
     *
     * @param impact the crater
     * @param f the position
     * @return true inside the furrow, never for craters without one
     */
    private static boolean inFurrow(Impact impact, Frame f) {
        return furrowLength(impact) > 0.0 && f.u() <= 0.0 && f.u() > -(radius(impact) + furrowLength(impact))
                && Math.abs(f.v()) < FURROW_WIDTH * impact.diameter() / 2.0;
    }

    /**
     * Gives the height of the bowl paraboloid with the rim rising towards its edge.
     *
     * @param impact the crater
     * @param f the position
     * @param ground original ground height
     * @return Y of the bowl surface
     */
    private static double bowl(Impact impact, Frame f, int ground) {
        double r2 = f.rho() * f.rho();
        return ground + rimHeight(impact, f) * r2 - DEPTH * impact.diameter() * (1.0 - r2);
    }

    /**
     * Gives the height of the central peak above the bowl.
     *
     * @param impact the crater
     * @param f the position
     * @return blocks above the bowl, 0 outside the peak and for small craters
     */
    private static double peak(Impact impact, Frame f) {
        double peakRadius = PEAK_RADIUS * impact.diameter();
        double distance = Math.hypot(f.u(), f.v());
        if (impact.size() != ImpactSize.LARGE || distance >= peakRadius) {
            return 0.0;
        }
        double share = distance / peakRadius;
        return PEAK_HEIGHT * impact.diameter() * (1.0 - share * share);
    }

    /**
     * Gives the new surface height: bowl with peak inside the rim, the falling rim outside, the furrow cut in.
     *
     * @param impact the crater
     * @param f the position
     * @param ground original ground height
     * @return Y of the new surface
     */
    private static double surface(Impact impact, Frame f, int ground) {
        double y;
        if (f.rho() < 1.0) {
            y = bowl(impact, f, ground) + peak(impact, f);
        } else if (f.rho() < RIM_OUTER) {
            y = ground + rimHeight(impact, f) * (1.0 - (f.rho() - 1.0) / (RIM_OUTER - 1.0));
        } else {
            y = ground;
        }
        return inFurrow(impact, f) ? Math.min(y, ground - FURROW_DEPTH) : y;
    }

    /**
     * Gives the thickness of the melt glass crust.
     *
     * @param f the position
     * @return 2 blocks in the inner half of the bowl, 1 further out
     */
    private static int melt(Frame f) {
        return f.rho() < 0.5 ? 2 : 1;
    }

    /**
     * Gives the lower edge of the breccia lens below the melt glass.
     *
     * @param impact the crater
     * @param f the position
     * @param ground original ground height
     * @return Y of the lens bottom
     */
    private static double lensBottom(Impact impact, Frame f, int ground) {
        return Math.round(bowl(impact, f, ground)) - melt(f) - LENS * impact.diameter() * (1.0 - f.rho() * f.rho());
    }

    /**
     * Gives the new ground height of a column: bowl, rim, central peak and furrow.
     *
     * @param impact the crater
     * @param x world X
     * @param z world Z
     * @param ground original ground height of the crater site
     * @return Y of the top solid block of the column after the impact
     */
    public static int floor(Impact impact, int x, int z, int ground) {
        return (int) Math.round(surface(impact, frame(impact, x - impact.x(), z - impact.z()), ground));
    }

    /**
     * Gives the zone of a block, relative to the original ground of the crater site.
     *
     * @param impact the crater
     * @param meteorite balls of the meteorite from {@link #meteorite(Impact, IntBinaryOperator)}
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @param ground original ground height of the crater site
     * @return the zone, empty outside the crater or above its new ground
     */
    static Optional<Zone> zone(Impact impact, List<Piece> meteorite, int x, int y, int z, int ground) {
        Frame f = frame(impact, x - impact.x(), z - impact.z());
        int top = (int) Math.round(surface(impact, f, ground));
        if (y > top) {
            return Optional.empty();
        }
        if (inMeteorite(meteorite, f, y)) {
            return Optional.of(Zone.METEORITE);
        }
        if (f.rho() < 1.0) {
            return inBowl(impact, f, y, top, ground);
        }
        if (inFurrow(impact, f)) {
            return y == top ? Optional.of(Zone.FURROW) : Optional.empty();
        }
        if (f.rho() < RIM_OUTER && y > ground || y == top && f.rho() < EJECTA_OUTER && ray(impact, f)) {
            return Optional.of(Zone.EJECTA);
        }
        if (y >= top - 1 && strewn(impact, f)) {
            return Optional.of(Zone.STREWN);
        }
        return Optional.empty();
    }

    /**
     * Gives the zone of a block inside the rim and below the new surface.
     *
     * @param impact the crater
     * @param f the position
     * @param y world Y
     * @param top Y of the new surface
     * @param ground original ground height
     * @return central peak, melt glass, breccia or shock zone, empty below the shock zone
     */
    private static Optional<Zone> inBowl(Impact impact, Frame f, int y, int top, int ground) {
        long bowlTop = Math.round(bowl(impact, f, ground));
        if (y > bowlTop) {
            return Optional.of(Zone.CENTRAL_PEAK);
        }
        if (y > top - melt(f)) {
            return Optional.of(Zone.MELT_GLASS);
        }
        double bottom = lensBottom(impact, f, ground);
        if (y > bottom) {
            return Optional.of(Zone.BRECCIA);
        }
        return y > bottom - SHOCK ? Optional.of(Zone.SHOCK) : Optional.empty();
    }

    /**
     * Tells whether a surface position lies on an ejecta ray.
     *
     * @param impact the crater
     * @param f the position
     * @return true on a ray that is open for the impact angle and reaches this far
     */
    private static boolean ray(Impact impact, Frame f) {
        double angle = Math.atan2(f.v(), f.u());
        boolean open = switch (impact.angle()) {
            case STEEP -> true;
            case OBLIQUE -> Math.cos(angle) > -0.2;
            case GRAZING -> Math.abs(Math.sin(angle)) > 0.6;
        };
        double turn = (angle + Math.PI) / (2.0 * Math.PI) * RAYS;
        int index = (int) Math.floor(turn);
        double reach = RIM_OUTER + (EJECTA_OUTER - RIM_OUTER) * SplitMix64.unit(SplitMix64.hash(impact.seed(),
                Math.floorMod(index, RAYS), 0));
        return open && turn - index < RAY_WIDTH && f.rho() < reach;
    }

    /**
     * Tells whether a position lies in the strewn field downrange.
     *
     * @param impact the crater
     * @param f the position
     * @return true beyond the rim up to three diameters downrange
     */
    private static boolean strewn(Impact impact, Frame f) {
        return f.u() > radius(impact) && f.u() < STREWN_REACH * impact.diameter()
                && Math.abs(f.v()) < impact.diameter();
    }

    /**
     * Tells whether a block lies in one of the meteorite's balls.
     *
     * @param meteorite balls of the meteorite
     * @param f the position
     * @param y world Y
     * @return true inside the meteorite
     */
    private static boolean inMeteorite(List<Piece> meteorite, Frame f, int y) {
        if (Math.abs(f.v()) > MAX_PIECE) {
            return false;
        }
        for (Piece piece : meteorite) {
            double du = f.u() - piece.u();
            double dv = f.v() - piece.v();
            double dy = y - piece.y();
            if (du * du + dv * dv + dy * dy <= piece.radius() * piece.radius()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Places the meteorite by impact angle: one ball under the centre, one under the high rim or splinters along
     * the furrow.
     *
     * @param impact the crater
     * @param groundAt original ground height at a world X and Z, read from the terrain noise
     * @return the balls of the meteorite, each centred on a whole block
     */
    static List<Piece> meteorite(Impact impact, IntBinaryOperator groundAt) {
        double r = impact.size() == ImpactSize.LARGE ? 4 + (impact.seed() & 1) : 1 + (impact.seed() >>> 1 & 1);
        List<Piece> pieces = new ArrayList<>();
        switch (impact.angle()) {
            case STEEP -> pieces.add(ball(impact, 0.0, r, groundAt));
            case OBLIQUE -> pieces.add(ball(impact, OBLIQUE_SHIFT * radius(impact), r, groundAt));
            case GRAZING -> {
                for (double u = -(radius(impact) + furrowLength(impact)); u <= radius(impact); u += SPLINTER_STEP) {
                    int dx = (int) Math.round(u * Math.cos(impact.azimuth()));
                    int dz = (int) Math.round(u * Math.sin(impact.azimuth()));
                    Frame at = frame(impact, dx, dz);
                    int ground = groundAt.applyAsInt(impact.x() + dx, impact.z() + dz);
                    pieces.add(new Piece(at.u(), at.v(), (int) Math.round(surface(impact, at, ground))
                            - SPLINTER_DEPTH, 1.0));
                }
            }
        }
        return pieces;
    }

    /**
     * Places one ball on the block nearest to a point on the flight line, touching the lens bottom from below.
     *
     * @param impact the crater
     * @param u blocks along the flight direction from the centre
     * @param r radius of the ball in blocks
     * @param groundAt original ground height at a world X and Z
     * @return the ball
     */
    private static Piece ball(Impact impact, double u, double r, IntBinaryOperator groundAt) {
        int dx = (int) Math.round(u * Math.cos(impact.azimuth()));
        int dz = (int) Math.round(u * Math.sin(impact.azimuth()));
        Frame at = frame(impact, dx, dz);
        int ground = groundAt.applyAsInt(impact.x() + dx, impact.z() + dz);
        return new Piece(at.u(), at.v(), (int) Math.round(lensBottom(impact, at, ground) - r), r);
    }
}
