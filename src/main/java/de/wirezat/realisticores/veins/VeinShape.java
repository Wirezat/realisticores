package de.wirezat.realisticores.veins;

import de.wirezat.realisticores.worldgen.Memo;
import de.wirezat.realisticores.worldgen.NoiseRank;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.ValueNoise;
import de.wirezat.realisticores.worldgen.VeinBody;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** The parts of an ore vein district at a position: veins, stockwork, bleaching, andesite cover and sinter. */
public final class VeinShape {
    static final double SPREAD_ALONG = 30.0;
    static final double SPREAD_ACROSS = 45.0;
    static final double WANDER = 4.0;
    static final double HALO = 4.0;
    static final double STOCKWORK_WIDTH = 9.0;
    static final double ANDESITE_EDGE = 18.0;
    static final int TOP_DEPTH = 20;
    static final int BOILING_DEPTH = 60;
    private static final double MAX_RELIEF = 384.0;
    private static final double STRIKE_SPREAD = Math.toRadians(15.0);
    private static final double BLIND_SHARE = 0.5;
    private static final double MIN_BLIND = 5.0;
    private static final double MAX_BLIND = 20.0;
    private static final double WANDER_WAVELENGTH = 30.0;
    private static final int STOCKWORK_DEPTH = 25;
    private static final double STOCKWORK_WAVELENGTH = 3.0;
    private static final double STOCKWORK_SHARE = 0.15;
    private static final int HALO_DEPTH = 30;
    private static final double HALO_WAVELENGTH = 6.0;
    private static final double HALO_SHARE = 0.78;
    private static final double HALO_FADE = 10.0;
    private static final double ANDESITE_WAVELENGTH = 20.0;
    private static final double COVER_WAVELENGTH = 40.0;
    private static final double SINTER_OFFSET = 30.0;
    private static final int MIN_SINTER = 10;
    private static final int MAX_SINTER = 20;
    private static final double SINTER_EDGE = 4.0;
    private static final double SINTER_WAVELENGTH = 12.0;
    private static final double BASIN_WAVELENGTH = 6.0;
    private static final double BASIN_SHARE = 0.12;
    private static final double DEEP_BASIN_SHARE = 0.05;
    private static final int BASIN_MARGIN = 2;
    private static final int SINTER_ROCK = 2;
    private static final Set<Block> SOIL = Set.of(Blocks.GRAVEL, Blocks.CLAY, Blocks.SNOW_BLOCK);
    private static final int CACHE_LIMIT = 4096;
    private static final long VEIN_SALT = 0x5645494E53L;
    private static final long WANDER_SALT = 0x57414E44L;
    private static final long STOCKWORK_SALT = 0x53544F43L;
    private static final long HALO_SALT = 0x48414C4FL;
    private static final long ANDESITE_SALT = 0x414E4445L;
    private static final long COVER_SALT = 0x434F5645L;
    private static final long SINTER_SALT = 0x53494E54L;
    private static final long BASIN_SALT = 0x4241534EL;

    private final VeinParams params;
    private final Memo<Long, List<Vein>> swarms = new Memo<>(CACHE_LIMIT);

    /**
     * A steep quartz vein of a district.
     *
     * @param x world X of its centre
     * @param z world Z of its centre
     * @param cos cosine of its strike
     * @param sin sine of its strike
     * @param halfLength half its length along strike
     * @param halfWidth half its mean thickness
     * @param slope shift across strike per block below the district's terrain height
     * @param bottomY Y of its lower end
     * @param blind depth of its head below the terrain, 0 if it reaches the surface
     * @param seed seed of its shape
     */
    record Vein(double x, double z, double cos, double sin, double halfLength, double halfWidth, double slope,
            double bottomY, double blind, long seed) {
    }

    /**
     * What a district holds at a block.
     *
     * @param zone the zone
     * @param shoot ore shoot factor, 1 outside the veins
     */
    public record Part(Zone zone, double shoot) {
    }

    /**
     * The sinter field of a district at the surface.
     *
     * @param x world X of its centre
     * @param z world Z of its centre
     * @param radius radius in blocks before its edge frays
     */
    record Field(double x, double z, int radius) {
    }

    /**
     * What the sinter field holds at a column.
     *
     * @param sinter true inside the terrace
     * @param water depth of a spring basin, 0 to 2
     * @param rim true for the raised sinter edge around a basin
     */
    public record Surface(boolean sinter, int water, boolean rim) {
    }

    /**
     * What one column of a district holds, worked out once per column.
     *
     * @param district the district
     * @param surfaceY terrain height of the column
     * @param r horizontal distance from the centre
     * @param cover thickness of the andesite cover in this column
     * @param veins veins that can cross this column
     */
    public record Column(District district, int surfaceY, double r, double cover, List<Vein> veins) {
    }

    /**
     * Creates the shape model.
     *
     * @param params district settings
     */
    public VeinShape(VeinParams params) {
        this.params = params;
    }

    /**
     * Gives how far the parts of a district can reach from its centre.
     *
     * @param params district settings
     * @return reach in blocks
     */
    static int reach(VeinParams params) {
        double slope = 1.0 / Math.tan(Math.toRadians(params.veinDip().min()));
        double across = SPREAD_ACROSS + MAX_RELIEF * slope + WANDER
                + Math.max(STOCKWORK_WIDTH, 1.5 * params.veinWidth().max() + HALO);
        double along = SPREAD_ALONG + params.veinLength().max() / 2.0 + VeinBody.FRAY;
        return (int) Math.ceil(Math.max(params.radius().max() + ANDESITE_EDGE, Math.hypot(across, along)));
    }

    /**
     * Gives the vein zone at a depth below the local terrain.
     *
     * @param depth blocks below the terrain
     * @return top, boiling or deep zone
     */
    static Zone veinZone(int depth) {
        return depth < TOP_DEPTH ? Zone.VEIN_TOP : depth < BOILING_DEPTH ? Zone.VEIN_BOILING : Zone.VEIN_DEEP;
    }

    /**
     * Tells whether the sinter terrace replaces a block.
     *
     * @param state block in the column, from the terrain down
     * @param rockDepth number of base stone blocks above it in the column
     * @return true for soil and for the top two blocks of bare or buried base stone
     */
    public static boolean sinterHost(BlockState state, int rockDepth) {
        if (state.is(BlockTags.BASE_STONE_OVERWORLD)) {
            return rockDepth < SINTER_ROCK;
        }
        return state.is(BlockTags.DIRT) || state.is(BlockTags.SAND) || SOIL.contains(state.getBlock());
    }

    /**
     * Works out what a column of a district holds.
     *
     * @param district the district
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param surfaceY terrain height of the column
     * @return the column
     */
    public Column column(District district, long seed, int x, int z, int surfaceY) {
        double r = Math.hypot(x - district.x(), z - district.z());
        double cover = params.cover().min() + (params.cover().max() - params.cover().min())
                * (ValueNoise.sample2(seed ^ district.salt() ^ COVER_SALT, x, z, COVER_WAVELENGTH) + 1.0) / 2.0;
        List<Vein> crossing = new ArrayList<>();
        for (Vein vein : swarm(district, seed)) {
            if (crosses(vein, district, surfaceY, x, z)) {
                crossing.add(vein);
            }
        }
        return new Column(district, surfaceY, r, cover, crossing);
    }

    /**
     * Gives the part of a district at a height of a worked-out column.
     *
     * @param column the column
     * @param x world X of the column
     * @param y world Y
     * @param z world Z of the column
     * @return the part, empty for plain rock or above the terrain
     */
    public Optional<Part> partAt(Column column, int x, int y, int z) {
        int depth = column.surfaceY() - y;
        if (depth < 0) {
            return Optional.empty();
        }
        District district = column.district();
        double haloGap = Double.MAX_VALUE;
        for (Vein vein : column.veins()) {
            double along = (x - vein.x()) * vein.cos() + (z - vein.z()) * vein.sin();
            double across = -(x - vein.x()) * vein.sin() + (z - vein.z()) * vein.cos();
            double plane = (district.surfaceY() - y) * vein.slope();
            double limit = 3.0 * vein.halfWidth() + Math.max(HALO, STOCKWORK_WIDTH);
            if (Math.abs(across - plane) > limit + WANDER + 1.0) {
                continue;
            }
            double centre = plane + WANDER * ValueNoise.sample2(vein.seed() ^ WANDER_SALT, along, y, WANDER_WAVELENGTH);
            double distance = Math.abs(across - centre);
            if (distance > limit) {
                continue;
            }
            double top = vein.blind() > 0.0 ? column.surfaceY() - vein.blind() : Double.POSITIVE_INFINITY;
            double taper = VeinBody.taper(vein.seed(), along, y, vein.halfLength(), vein.bottomY(), top);
            if (distance > Math.max(3.0 * vein.halfWidth() * taper + HALO, STOCKWORK_WIDTH * taper) + 1.0) {
                continue;
            }
            double half = vein.halfWidth() * VeinBody.swell(vein.seed(), along, y) * taper;
            if (distance <= half || stockwork(vein, depth, distance, along, x, y, z)) {
                return Optional.of(new Part(veinZone(depth), VeinBody.shoot(vein.seed(), along, y)));
            }
            if (taper > 0.0) {
                haloGap = Math.min(haloGap, distance - half);
            }
        }
        if (depth < HALO_DEPTH && haloGap <= HALO && NoiseRank.rank3(district.salt() ^ HALO_SALT, x, y, z,
                HALO_WAVELENGTH) < HALO_SHARE * Math.min(1.0, (HALO_DEPTH - depth) / HALO_FADE)) {
            return Optional.of(new Part(Zone.BLEACHED, 1.0));
        }
        if (depth >= column.cover() || column.r() > district.radius() + ANDESITE_EDGE + 1.0) {
            return Optional.empty();
        }
        double edge = column.r() + ANDESITE_EDGE
                * ValueNoise.sample3(district.salt() ^ ANDESITE_SALT, x, y, z, ANDESITE_WAVELENGTH);
        return edge < district.radius() ? Optional.of(new Part(Zone.ANDESITE, 1.0)) : Optional.empty();
    }

    /**
     * Tells whether a block belongs to the stockwork of fine veinlets around the head of a vein.
     *
     * @param vein the vein
     * @param depth blocks below the terrain
     * @param distance distance from the vein plane
     * @param along position along strike
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return true inside a veinlet, widest at the surface and thinning out toward the vein ends
     */
    static boolean stockwork(Vein vein, int depth, double distance, double along, int x, int y, int z) {
        if (vein.blind() > 0.0 || depth >= STOCKWORK_DEPTH) {
            return false;
        }
        double full = STOCKWORK_WIDTH * (1.0 - (double) depth / STOCKWORK_DEPTH);
        if (distance > full || distance > full * VeinBody.taper(vein.seed(), along, y, vein.halfLength(),
                vein.bottomY(), Double.POSITIVE_INFINITY)) {
            return false;
        }
        double rank = NoiseRank.rank3(vein.seed() ^ STOCKWORK_SALT, x, y, z, STOCKWORK_WAVELENGTH);
        return Math.abs(rank - 0.5) > (1.0 - STOCKWORK_SHARE) / 2.0;
    }

    /**
     * Gives the sinter field of a district.
     *
     * @param district the district
     * @param seed world seed
     * @return centre and radius of the field
     */
    Field field(District district, long seed) {
        SplitMix64 rng = new SplitMix64(SplitMix64.mix(seed ^ district.salt() ^ SINTER_SALT));
        double angle = rng.nextDouble() * 2.0 * Math.PI;
        double offset = rng.nextDouble() * SINTER_OFFSET;
        return new Field(district.x() + Math.cos(angle) * offset, district.z() + Math.sin(angle) * offset,
                rng.nextInt(MIN_SINTER, MAX_SINTER));
    }

    /**
     * Gives what the sinter field holds at a column.
     *
     * @param district the district
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return terrace, basin depth and rim of the column
     */
    public Surface surface(District district, long seed, int x, int z) {
        Field field = field(district, seed);
        if (!inside(district, seed, field, x, z, 0.0)) {
            return new Surface(false, 0, false);
        }
        int water = water(district, seed, field, x, z);
        boolean rim = water == 0 && (water(district, seed, field, x + 1, z) > 0
                || water(district, seed, field, x - 1, z) > 0 || water(district, seed, field, x, z + 1) > 0
                || water(district, seed, field, x, z - 1) > 0);
        return new Surface(true, water, rim);
    }

    /**
     * Tells whether a column lies inside the frayed edge of the terrace, less a margin.
     *
     * @param district the district
     * @param seed world seed
     * @param field the sinter field
     * @param x world X
     * @param z world Z
     * @param margin blocks kept clear of the edge
     * @return true inside
     */
    private static boolean inside(District district, long seed, Field field, int x, int z, double margin) {
        double edge = field.radius()
                + SINTER_EDGE * ValueNoise.sample2(seed ^ district.salt() ^ SINTER_SALT, x, z, SINTER_WAVELENGTH);
        return Math.hypot(x - field.x(), z - field.z()) <= edge - margin;
    }

    /**
     * Gives the depth of a spring basin at a column: basins sit in hollows well inside the terrace.
     *
     * @param district the district
     * @param seed world seed
     * @param field the sinter field
     * @param x world X
     * @param z world Z
     * @return 0 without a basin, else 1 or 2
     */
    private static int water(District district, long seed, Field field, int x, int z) {
        for (int dx = -BASIN_MARGIN; dx <= BASIN_MARGIN; dx++) {
            for (int dz = -BASIN_MARGIN; dz <= BASIN_MARGIN; dz++) {
                if (!inside(district, seed, field, x + dx, z + dz, 0.0)) {
                    return 0;
                }
            }
        }
        double rank = NoiseRank.rank(seed ^ district.salt() ^ BASIN_SALT, x, z, BASIN_WAVELENGTH);
        return rank < DEEP_BASIN_SHARE ? 2 : rank < BASIN_SHARE ? 1 : 0;
    }

    /**
     * Tells whether a vein can pass through a column anywhere between its lower end and the terrain.
     *
     * @param vein the vein
     * @param district the district
     * @param surfaceY terrain height of the column
     * @param x world X
     * @param z world Z
     * @return true if some height of the column may lie in the vein, its stockwork or its bleaching
     */
    private static boolean crosses(Vein vein, District district, int surfaceY, int x, int z) {
        double along = (x - vein.x()) * vein.cos() + (z - vein.z()) * vein.sin();
        if (Math.abs(along) > vein.halfLength() + VeinBody.FRAY) {
            return false;
        }
        double across = -(x - vein.x()) * vein.sin() + (z - vein.z()) * vein.cos();
        double high = (district.surfaceY() - surfaceY) * vein.slope();
        double low = (district.surfaceY() - vein.bottomY() + VeinBody.FRAY) * vein.slope();
        double margin = WANDER + Math.max(STOCKWORK_WIDTH, 3.0 * vein.halfWidth() + HALO);
        return across >= Math.min(low, high) - margin && across <= Math.max(low, high) + margin;
    }

    /**
     * Gives the veins of a district, rolled once.
     *
     * @param district the district
     * @param seed world seed
     * @return the veins
     */
    List<Vein> swarm(District district, long seed) {
        return swarms.get(seed ^ district.salt(), key -> roll(district, key));
    }

    /**
     * Rolls the veins of a district: steep veins of roughly one direction around its centre.
     *
     * @param district the district
     * @param key seed of the swarm
     * @return the veins
     */
    private List<Vein> roll(District district, long key) {
        SplitMix64 rng = new SplitMix64(SplitMix64.mix(key ^ VEIN_SALT));
        double cos = Math.cos(district.strike());
        double sin = Math.sin(district.strike());
        List<Vein> list = new ArrayList<>();
        for (int i = params.veins().pick(rng); i > 0; i--) {
            double strike = district.strike() + rng.nextDouble(-STRIKE_SPREAD, STRIKE_SPREAD);
            double along = rng.nextDouble(-SPREAD_ALONG, SPREAD_ALONG);
            double across = rng.nextDouble(-SPREAD_ACROSS, SPREAD_ACROSS);
            double dip = Math.toRadians(params.veinDip().pick(rng));
            double slope = Math.cos(dip) / Math.sin(dip) * (rng.nextDouble() < 0.5 ? -1.0 : 1.0);
            double blind = rng.nextDouble() < BLIND_SHARE ? rng.nextDouble(MIN_BLIND, MAX_BLIND) : 0.0;
            list.add(new Vein(district.x() + along * cos - across * sin, district.z() + along * sin + across * cos,
                    Math.cos(strike), Math.sin(strike), params.veinLength().pick(rng) / 2.0,
                    params.veinWidth().pick(rng) / 2.0, slope, params.veinEnd().pick(rng), blind, rng.nextLong()));
        }
        return List.copyOf(list);
    }
}
