package de.wirezat.realisticores.fantasy;

import de.wirezat.realisticores.OreConfig;
import de.wirezat.realisticores.laterite.Laterite;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.MineralRoll;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;

/** Turns part of the rooted dirt of lush caves into prometheum root soil, in its chunk and the eight around it. */
public class PrometheumRootsFeature extends Feature<NoneFeatureConfiguration> {
    static final String ORE = "prometheum";
    static final String ZONE = "LUSH_ROOTS";

    /** Creates the feature. */
    public PrometheumRootsFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    /**
     * Finds the prometheum of the laterite minerals that forms in lush caves.
     *
     * @param minerals minerals the laterite deposit places
     * @return the mineral, empty while it is not placed
     */
    static Optional<ActiveMineral> prometheum(List<ActiveMineral> minerals) {
        return minerals.stream().filter(m -> m.ore().equals(ORE) && m.zones().contains(ZONE)).findFirst();
    }

    /**
     * Picks the block that replaces one block of a lush cave.
     *
     * @param prometheum the prometheum mineral
     * @param seed world seed
     * @param old the block in the world
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return the root soil if the block is rooted dirt and the roll hits, empty to keep it
     */
    static Optional<BlockState> replace(ActiveMineral prometheum, long seed, BlockState old, int x, int y, int z) {
        if (!old.is(Blocks.ROOTED_DIRT) || MineralRoll.roll(seed, ORE, x, y, z) >= prometheum.fractionFor(ZONE)) {
            return Optional.empty();
        }
        return BlockIds.state(prometheum.blockFor(ZONE));
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        Optional<ActiveMineral> prometheum = prometheum(OreConfig.resolved().minerals(Laterite.ID));
        if (level.getLevel().dimension() != Level.OVERWORLD || prometheum.isEmpty()) {
            return false;
        }
        ChunkPos center = new ChunkPos(context.origin());
        boolean placed = false;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                placed |= scan(level, level.getChunk(center.x + dx, center.z + dz), prometheum.get());
            }
        }
        return placed;
    }

    /**
     * Rolls every rooted dirt of the lush caves in one chunk.
     *
     * @param level the world
     * @param chunk a chunk within the feature's write radius
     * @param prometheum the prometheum mineral
     * @return true if any block changed
     */
    static boolean scan(WorldGenLevel level, ChunkAccess chunk, ActiveMineral prometheum) {
        long seed = level.getSeed();
        ChunkPos chunkPos = chunk.getPos();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        boolean placed = false;
        for (int i = 0; i < chunk.getSectionsCount(); i++) {
            LevelChunkSection section = chunk.getSection(i);
            if (!section.maybeHas(state -> state.is(Blocks.ROOTED_DIRT))) {
                continue;
            }
            int baseY = SectionPos.sectionToBlockCoord(chunk.getSectionYFromSectionIndex(i));
            for (int lx = 0; lx < 16; lx++) {
                for (int lz = 0; lz < 16; lz++) {
                    for (int ly = 0; ly < 16; ly++) {
                        pos.set(chunkPos.getBlockX(lx), baseY + ly, chunkPos.getBlockZ(lz));
                        Optional<BlockState> next = replace(prometheum, seed, section.getBlockState(lx, ly, lz),
                                pos.getX(), pos.getY(), pos.getZ());
                        if (next.isPresent() && chunk.getNoiseBiome(QuartPos.fromBlock(pos.getX()),
                                QuartPos.fromBlock(pos.getY()), QuartPos.fromBlock(pos.getZ()))
                                .is(Biomes.LUSH_CAVES)) {
                            placed |= level.setBlock(pos, next.get(), Block.UPDATE_CLIENTS);
                        }
                    }
                }
            }
        }
        return placed;
    }
}
