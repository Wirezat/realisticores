package de.wirezat.realisticores.ophiolite;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.worldgen.NoiseRank;
import de.wirezat.realisticores.worldgen.ValueNoise;
import java.util.Optional;
import net.minecraft.world.level.block.Block;

/** Decides the footprint, the lens and the rock of a massif at a block; pure, without world access. */
public final class MassifShape {
    private static final long EDGE_SALT = 0x4F5048454447L;
    private static final long RIM_SALT = 0x4F504852494DL;
    private static final long TOP_SALT = 0x4F5048544F50L;
    private static final long VEIN_SALT = 0x4F504856454EL;
    private static final double RIM_WAVE = 0.1;
    private static final double TOP_WAVE = 2.0;

    private final OphioliteParams params;

    /**
     * Creates the shape rule.
     *
     * @param params generation settings
     */
    public MassifShape(OphioliteParams params) {
        this.params = params;
    }

    /**
     * Gives the relative position of a column in the footprint, with a frayed rim.
     *
     * @param m the massif
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return 0 at the centre, 1 on the rim, above 1 outside
     */
    public double edge(Massif m, long seed, double x, double z) {
        double dx = x - m.x();
        double dz = z - m.z();
        double u = dx * Math.cos(m.angle()) + dz * Math.sin(m.angle());
        double v = -dx * Math.sin(m.angle()) + dz * Math.cos(m.angle());
        OphioliteParams.BodyParams body = params.body();
        return Math.hypot(u / m.halfLong(), v / m.halfShort())
                / (1.0 + body.edgeNoise() * ValueNoise.sample2(seed ^ EDGE_SALT, x, z, body.edgeWavelength()));
    }

    /**
     * Chooses the rock of a massif at a block.
     *
     * @param m the massif
     * @param seed world seed
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @param surfaceY top solid block of the column before carving
     * @return serpentinite or peridotite; empty outside the footprint and below the lens
     */
    public Optional<Block> rock(Massif m, long seed, int x, int y, int z, int surfaceY) {
        return rock(m, seed, x, y, z, surfaceY, edge(m, seed, x, z));
    }

    /**
     * Chooses the rock of a massif at a block whose column position is known.
     *
     * @param m the massif
     * @param seed world seed
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @param surfaceY top solid block of the column before carving
     * @param edge result of {@link #edge} for the column
     * @return serpentinite or peridotite; empty outside the footprint and below the lens
     */
    public Optional<Block> rock(Massif m, long seed, int x, int y, int z, int surfaceY, double edge) {
        int depth = surfaceY - y;
        if (edge > 1.0 || depth < 0 || depth >= m.depth() * (1.0 - edge * edge)) {
            return Optional.empty();
        }
        OphioliteParams.SerpentinizationParams s = params.serpentinization();
        double inner = 1.0 - edge;
        boolean rim = inner < s.rim() - RIM_WAVE || inner < s.rim() + RIM_WAVE
                && inner < s.rim() + RIM_WAVE * ValueNoise.sample3(seed ^ RIM_SALT, x, y, z, s.wavelength());
        boolean top = depth < s.top() - TOP_WAVE || depth < s.top() + TOP_WAVE
                && depth < s.top() + TOP_WAVE * ValueNoise.sample2(seed ^ TOP_SALT, x, z, s.wavelength());
        boolean serpentine = rim || top
                || Math.abs(NoiseRank.rank3(seed ^ VEIN_SALT, x, y, z, s.wavelength()) - 0.5) < s.veinShare() / 2;
        return Optional.of(serpentine ? ModBlocks.SERPENTINITE.get() : ModBlocks.PERIDOTITE.get());
    }

    /**
     * Gives the farthest a massif can reach from its centre.
     *
     * @param m the massif
     * @return radius in blocks that holds the whole footprint
     */
    public double reach(Massif m) {
        return m.halfLong() * (1.0 + params.body().edgeNoise());
    }
}
