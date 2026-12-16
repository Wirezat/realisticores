package de.wirezat.realisticores.ophiolite;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.NoiseRank;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** Writes the massifs into a chunk: serpentinite, peridotite and chromitite lenses, barren soil and outcrops. */
public final class OphioliteCarver {
    private static final long BARREN_SALT = 0x4F50484241524EL;

    private final OphioliteParams params;
    private final MassifGenerator generator;
    private final Pods pods;
    private final Optional<BlockState> podOre;

    /**
     * Creates the carver.
     *
     * @param params generation settings
     * @param generator source of the massifs
     * @param podOre block of the chromitite lenses, empty while their ore is off
     */
    public OphioliteCarver(OphioliteParams params, MassifGenerator generator, Optional<BlockState> podOre) {
        this.params = params;
        this.generator = generator;
        this.pods = new Pods(params);
        this.podOre = podOre;
    }

    /**
     * Tells whether a footprint column carries barren soil.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @return true on {@code barrenShare} of the columns, in patches
     */
    public boolean barren(long seed, int x, int z) {
        OphioliteParams.SurfaceParams s = params.surface();
        return NoiseRank.rank(seed ^ BARREN_SALT, x, z, s.barrenWavelength()) < s.barrenShare();
    }

    /**
     * Writes every massif that touches a chunk.
     *
     * @param chunk the chunk after its surface is built
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @return true if any block changed
     */
    public boolean carve(ChunkAccess chunk, long seed, TerrainProbe probe) {
        ChunkPos pos = chunk.getPos();
        List<Massif> massifs = generator.massifsNear(seed, probe, pos.getMinBlockX(), pos.getMinBlockZ(),
                pos.getMaxBlockX(), pos.getMaxBlockZ());
        if (massifs.isEmpty()) {
            return false;
        }
        MassifShape shape = generator.shape();
        List<List<Pod>> lenses = massifs.stream()
                .map(m -> podOre.isPresent() ? pods.of(m, seed) : List.<Pod>of()).toList();
        BlockState serpentinite = ModBlocks.SERPENTINITE.get().defaultBlockState();
        BlockState coarse = Blocks.COARSE_DIRT.defaultBlockState();
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        return ChunkColumns.forEach(pos, (localX, localZ, x, z) -> {
            Massif m = null;
            List<Pod> lens = List.of();
            double edge = 2.0;
            for (int i = 0; i < massifs.size(); i++) {
                edge = shape.edge(massifs.get(i), seed, x, z);
                if (edge <= 1.0) {
                    m = massifs.get(i);
                    lens = lenses.get(i);
                    break;
                }
            }
            if (m == null) {
                return false;
            }
            int ground = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ);
            int soil = 0;
            while (chunk.getBlockState(block.set(x, ground - soil, z)).is(BlockTags.DIRT)) {
                soil++;
            }
            boolean changed = false;
            int bottom = ground - (int) Math.ceil(m.depth() * (1.0 - edge * edge));
            for (int y = ground; y >= bottom; y--) {
                if (!chunk.getBlockState(block.set(x, y, z)).is(BlockTags.BASE_STONE_OVERWORLD)) {
                    continue;
                }
                Optional<Block> rock = shape.rock(m, seed, x, y, z, ground, edge);
                if (rock.isPresent()) {
                    chunk.setBlockState(block, rock.get() == ModBlocks.PERIDOTITE.get()
                            && Pods.holds(lens, x, ground - y, z) ? podOre.orElseThrow()
                            : rock.get().defaultBlockState(), false);
                    changed = true;
                }
            }
            BlockState below = chunk.getBlockState(block.set(x, ground - 1, z));
            BlockState top = chunk.getBlockState(block.set(x, ground, z));
            if (soil == 1 && (below.is(ModBlocks.SERPENTINITE.get()) || below.is(ModBlocks.PERIDOTITE.get()))) {
                chunk.setBlockState(block, serpentinite, false);
                return true;
            }
            if ((top.is(Blocks.GRASS_BLOCK) || top.is(Blocks.DIRT)) && barren(seed, x, z)) {
                chunk.setBlockState(block, coarse, false);
                return true;
            }
            return changed;
        });
    }
}
