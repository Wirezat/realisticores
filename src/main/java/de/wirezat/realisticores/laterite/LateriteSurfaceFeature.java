package de.wirezat.realisticores.laterite;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.coal.CoalPiecesBlock;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.LevelTerrainProbe;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Lays loose limonite pieces over shallow laterite crust and, denser, over gaps of broken-up crust. */
public class LateriteSurfaceFeature extends Feature<NoneFeatureConfiguration> {
    private static final long SALT = 0x4C4154504945L;

    /** Creates the feature. */
    public LateriteSurfaceFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /**
     * Counts the loose pieces on a column.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param depth blocks from the surface block to the crust top, or to the ore zone in a gap
     * @param closed true over closed crust, false over a gap of broken-up crust
     * @param surface surface settings
     * @return 0 to 4 pieces, fewer the deeper the crust lies
     */
    public static int pieces(long seed, int x, int z, int depth, boolean closed, LateriteParams.SurfaceParams surface) {
        if (depth > surface.looseMaxDepth()) {
            return 0;
        }
        double density = closed ? surface.looseDensity() : surface.brokenDensity();
        if (SplitMix64.unit(SplitMix64.hash(seed ^ SALT, x, z)) >= density * (1.0 - depth
                / (surface.looseMaxDepth() + 1.0))) {
            return 0;
        }
        double r = SplitMix64.unit(SplitMix64.hash(seed ^ SALT ^ 1L, x, z));
        return r < 0.7 ? 1 : r < 0.9 ? 2 : r < 0.97 ? 3 : 4;
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.OVERWORLD || !OreConfig.resolved().active(Laterite.ID)) {
            return false;
        }
        LateriteCarver carver = Laterites.carver();
        Optional<TerrainProbe> found = LevelTerrainProbe.of(level.getLevel());
        if (found.isEmpty() || !carver.oreOn("laterite_iron")) {
            return false;
        }
        TerrainProbe probe = found.get();
        long seed = level.getSeed();
        LateriteParams.SurfaceParams surface = carver.field().params().surface();
        return ChunkColumns.forEach(new ChunkPos(context.origin()), (localX, localZ, x, z) -> {
            int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
            boolean water = !level.getFluidState(new BlockPos(x, ground + 1, z)).isEmpty();
            return carver.field().profile(seed, x, z, carver.column(seed, probe, x, z, ground, water))
                    .filter(profile -> holdsLaterite(level.getBlockState(new BlockPos(x, ground, z))))
                    .map(profile -> place(level, x, z, pieces(seed, x, z, ground - profile.crustTop(),
                            profile.closed(), surface))).orElse(false);
        });
    }

    /**
     * Tells whether the carver wrote this column.
     *
     * @param top top block of the column
     * @return true for laterite soil and bare laterite crust
     */
    private static boolean holdsLaterite(BlockState top) {
        return top.is(ModBlocks.LATERITE_DIRT.get()) || top.is(ModBlocks.LATERITE_GRASS_BLOCK.get())
                || top.is(ModBlocks.LATERITE_IRON_ORE.get());
    }

    /**
     * Lays loose limonite on top of a column.
     *
     * @param level the world
     * @param x world X
     * @param z world Z
     * @param count number of pieces, 0 for none
     * @return true if pieces were placed
     */
    private static boolean place(WorldGenLevel level, int x, int z, int count) {
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), z);
        BlockState ground = level.getBlockState(pos.below());
        if (count == 0 || !level.isEmptyBlock(pos) || ground.is(BlockTags.ICE) || ground.is(BlockTags.SNOW)) {
            return false;
        }
        BlockState state = ModBlocks.LIMONITE_PIECES.get().defaultBlockState().setValue(CoalPiecesBlock.PIECES, count);
        return state.canSurvive(level, pos) && level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
