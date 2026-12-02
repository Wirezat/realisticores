package de.wirezat.realisticores.beachplacer;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.config.MineralConfig;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.DepositType;
import de.wirezat.realisticores.ore.LocateTarget;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.neoforged.neoforge.common.ModConfigSpec;

/** Beach placer: dark layers of heavy mineral sand in beach and dune sand on heavy mineral coasts. */
public final class BeachPlacer implements DepositType {
    public static final String ID = "beach_placer";
    public static final BeachPlacer INSTANCE = new BeachPlacer();

    private static final int STEP = 8;

    private BeachPlacer() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public ModConfigSpec spec() {
        return BeachPlacerConfig.SPEC;
    }

    @Override
    public MineralConfig minerals() {
        return BeachPlacerConfig.MINERALS;
    }

    @Override
    public Set<String> zones() {
        return Set.of("SWASH", "BEACH", "DUNE");
    }

    @Override
    public void invalidate() {
        BeachPlacers.invalidate();
    }

    @Override
    public void carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        if (generates(OreConfig.resolved().minerals(ID))) {
            BeachPlacers.carver().carve(chunk, seed, probe, seaLevel);
        }
    }

    /**
     * Tells whether the beach placer generates at all.
     *
     * @param minerals active minerals of the beach placer
     * @return true while at least one of its ores is switched on
     */
    static boolean generates(List<ActiveMineral> minerals) {
        return minerals.stream().anyMatch(ActiveMineral::enabled);
    }

    @Override
    public List<LocateTarget> locateTargets() {
        return List.of(new LocateTarget(ID, (seed, probe, origin, limit) -> generates(OreConfig.resolved().minerals(ID))
                ? nearest(BeachPlacers.carver(), seed, probe, origin.getX(), origin.getZ(),
                        Math.min(BeachPlacerConfig.params().searchLimit(), limit))
                : Optional.empty()));
    }

    /**
     * Searches outwards in rings for the nearest beach column with layers, from biomes and noise only.
     *
     * @param carver the carver with field and coast grid
     * @param seed world seed
     * @param probe reader for the biomes
     * @param x start X
     * @param z start Z
     * @param radius farthest distance in blocks
     * @return the column, or empty if none lies within the radius
     */
    static Optional<BlockPos> nearest(BeachPlacerCarver carver, long seed, TerrainProbe probe, int x, int z,
            int radius) {
        BeachField field = carver.field();
        int rise = field.params().openRise() + 1;
        IntBinaryOperator biomes = BeachPlacerCarver.biomes(probe);
        for (int ring = 0; ring <= radius; ring += STEP) {
            int side = Math.max(1, ring / STEP * 2);
            for (int k = 0; k < side * 4; k++) {
                int edge = k / side;
                int along = -ring + (k % side) * STEP;
                int cx = x + (edge == 0 ? along : edge == 1 ? ring : edge == 2 ? -along : -ring);
                int cz = z + (edge == 0 ? -ring : edge == 1 ? along : edge == 2 ? ring : -along);
                if (field.province(seed, cx, cz)
                        && biomes.applyAsInt(cx, cz) == CoastGrid.BEACH
                        && field.layers(seed, cx, cz, carver.coast(seed, probe, cx, cz), rise).length > 0) {
                    return Optional.of(new BlockPos(cx, 0, cz));
                }
            }
        }
        return Optional.empty();
    }
}
