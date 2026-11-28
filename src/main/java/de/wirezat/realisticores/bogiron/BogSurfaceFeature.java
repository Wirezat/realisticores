package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.coal.CoalPiecesBlock;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.IntRange;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.QuartPos;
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

/** Lays limonite pieces over shallow crusts and on lake shores, and iron sheen on the water over ore. */
public class BogSurfaceFeature extends Feature<NoneFeatureConfiguration> {
    /** Creates the feature. */
    public BogSurfaceFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        if (level.getLevel().dimension() != Level.OVERWORLD || !OreConfig.resolved().active(BogIronDeposit.ID)) {
            return false;
        }
        long seed = level.getSeed();
        BogCarver carver = BogIron.carver();
        return ChunkColumns.forEach(new ChunkPos(context.origin()), (localX, localZ, x, z) -> {
            Site site = site(level, x, z);
            Optional<IntRange> crust = carver.field().crust(seed, x, z, site)
                    .filter(found -> carver.holdsCrust(level.getBlockState(new BlockPos(x, found.max(), z))));
            boolean lakeOre = crust.isEmpty() && carver.field().lakeBed(seed, x, z, site)
                    && carver.holdsLakeOre(level.getBlockState(new BlockPos(x, site.groundY(), z)));
            if (site.waterDepth() == 0 && crust.isPresent()) {
                return carver.oreOn("bog_iron")
                        && pieces(level, x, z, carver.hint().pieces(seed, x, z, site.groundY() - crust.get().max()));
            }
            BlockPos surface = new BlockPos(x, site.groundY() + site.waterDepth() + 1, z);
            if (site.waterDepth() > 0 && (lakeOre || crust.isPresent()) && carver.hint().sheen(seed, x, z)
                    && !level.getBiome(surface).value().coldEnoughToSnow(surface)) {
                return sheen(level, surface);
            }
            return site.waterDepth() == 0 && carver.oreOn("lake_iron") && carver.hint().shorePieces(seed, x, z)
                    && nextToLakeOre(level, seed, x, z)
                    && pieces(level, x, z, 1);
        });
    }

    /**
     * Reads a column of the world the way the carver did.
     *
     * @param level the world
     * @param x world X
     * @param z world Z
     * @return the column
     */
    private static Site site(WorldGenLevel level, int x, int z) {
        int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
        int top = level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z) - 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        int water = 0;
        while (ground + water < top && level.getFluidState(pos.set(x, ground + water + 1, z)).isSource()) {
            water++;
        }
        return Site.of(ground, level.getSeaLevel(), water,
                level.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(ground), QuartPos.fromBlock(z)));
    }

    /**
     * Tells whether a neighbouring column holds lake ore.
     *
     * @param level the world
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return true if one of the four neighbours is a lake ore column
     */
    private static boolean nextToLakeOre(WorldGenLevel level, long seed, int x, int z) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int nx = x + side.getStepX();
            int nz = z + side.getStepZ();
            Site site = site(level, nx, nz);
            if (BogIron.carver().field().lakeBed(seed, nx, nz, site) && BogIron.carver()
                    .holdsLakeOre(level.getBlockState(new BlockPos(nx, site.groundY(), nz)))) {
                return true;
            }
        }
        return false;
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
    private static boolean pieces(WorldGenLevel level, int x, int z, int count) {
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), z);
        BlockState ground = level.getBlockState(pos.below());
        if (count == 0 || !level.isEmptyBlock(pos) || ground.is(BlockTags.ICE) || ground.is(BlockTags.SNOW)) {
            return false;
        }
        BlockState state = ModBlocks.LIMONITE_PIECES.get().defaultBlockState().setValue(CoalPiecesBlock.PIECES, count);
        return state.canSurvive(level, pos) && level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }

    /**
     * Lays iron sheen on the water surface.
     *
     * @param level the world
     * @param pos the air block right above the water
     * @return true if sheen was placed
     */
    private static boolean sheen(WorldGenLevel level, BlockPos pos) {
        return level.isEmptyBlock(pos)
                && level.setBlock(pos, ModBlocks.IRON_SHEEN.get().defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
