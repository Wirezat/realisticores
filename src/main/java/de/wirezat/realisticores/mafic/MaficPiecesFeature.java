package de.wirezat.realisticores.mafic;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.coal.CoalPiecesBlock;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.LevelTerrainProbe;
import de.wirezat.realisticores.worldgen.SplitMix64;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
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

/** Lays loose chromitite and magnetitite pieces on the ground near the outcrop of their layers. */
public class MaficPiecesFeature extends Feature<NoneFeatureConfiguration> {
    private static final long SALT = 0x4D4146434E54L;

    /** Creates the feature. */
    public MaficPiecesFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        Optional<TerrainProbe> found = LevelTerrainProbe.of(level.getLevel());
        if (level.getLevel().dimension() != Level.OVERWORLD || !OreConfig.resolved().active(MaficIntrusion.ID)
                || found.isEmpty()) {
            return false;
        }
        TerrainProbe probe = found.get();
        long seed = level.getSeed();
        ChunkPos chunk = new ChunkPos(context.origin());
        IntrusionGenerator generator = MaficIntrusions.generator();
        List<Site> sites = generator.sitesNear(seed, probe, chunk.getMinBlockX(), chunk.getMinBlockZ(),
                chunk.getMaxBlockX(), chunk.getMaxBlockZ());
        MaficHints hints = MaficIntrusions.hints();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (Site site : sites) {
            Intrusion intrusion = generator.intrusion(site, probe);
            placed |= ChunkColumns.forEach(chunk, (localX, localZ, x, z) -> {
                int rockY = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1;
                if (level.getBlockState(pos.set(x, rockY, z)).is(ModBlocks.GOSSAN.get())) {
                    return false;
                }
                while (level.getBlockState(pos.set(x, rockY, z)).is(BlockTags.DIRT)) {
                    rockY--;
                }
                return switch (hints.hint(intrusion, x, rockY, z)) {
                    case CHROMITITE_PIECES -> place(level, ModBlocks.CHROMITITE_PIECES.get(), site.salt(), x, z);
                    case MAGNETITITE_PIECES -> place(level, ModBlocks.MAGNETITITE_PIECES.get(), site.salt(), x, z);
                    default -> false;
                };
            });
        }
        return placed;
    }

    /**
     * Lays one to four loose pieces on top of a column.
     *
     * @param level the world
     * @param pieces block of the pieces
     * @param salt seed of the intrusion
     * @param x world X
     * @param z world Z
     * @return true if pieces were placed
     */
    private static boolean place(WorldGenLevel level, CoalPiecesBlock pieces, long salt, int x, int z) {
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE_WG, x, z), z);
        BlockState ground = level.getBlockState(pos.below());
        if (!level.isEmptyBlock(pos) || ground.is(BlockTags.ICE) || ground.is(BlockTags.SNOW)) {
            return false;
        }
        double r = SplitMix64.unit(SplitMix64.hash(salt ^ SALT, x, z));
        BlockState state = pieces.defaultBlockState().setValue(CoalPiecesBlock.PIECES,
                r < 0.7 ? 1 : r < 0.9 ? 2 : r < 0.97 ? 3 : 4);
        return state.canSurvive(level, pos) && level.setBlock(pos, state, Block.UPDATE_CLIENTS);
    }
}
