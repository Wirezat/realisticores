package de.wirezat.realisticores.beachplacer;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.RealisticOres;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.function.IntBinaryOperator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** Lays heavy mineral sand layers into the beach and dune sand of a chunk. */
public final class BeachPlacerCarver {
    public static final TagKey<Biome> BIOMES = TagKey.create(Registries.BIOME,
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "beach_placer_biomes"));
    public static final TagKey<Block> HOSTS = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(RealisticOres.MOD_ID, "beach_placer_hosts"));

    private final BeachField field;
    private final CoastGrid grid;

    /**
     * Creates the carver.
     *
     * @param params beach placer settings
     */
    public BeachPlacerCarver(BeachPlacerParams params) {
        this.field = new BeachField(params);
        this.grid = new CoastGrid(params.coast());
    }

    /**
     * Gives the field rule of the carver.
     *
     * @return the field
     */
    public BeachField field() {
        return field;
    }

    /**
     * Gives the coast distances of a column from the biome samples, without reading terrain heights.
     *
     * @param seed world seed
     * @param probe reader for the biomes
     * @param x world X
     * @param z world Z
     * @return the coast distances
     */
    public CoastGrid.Coast coast(long seed, TerrainProbe probe, int x, int z) {
        return grid.at(seed, biomes(probe), x, z);
    }

    /**
     * Sorts the biome at a position for the coast grid.
     *
     * @param probe reader for the biomes
     * @return biome kind by X and Z
     */
    static IntBinaryOperator biomes(TerrainProbe probe) {
        return (x, z) -> probe.biome(x, probe.seaLevel(), z)
                .map(b -> b.is(BiomeTags.IS_OCEAN) ? CoastGrid.OCEAN : b.is(BIOMES) ? CoastGrid.BEACH : CoastGrid.OTHER)
                .orElse(CoastGrid.OTHER);
    }

    /**
     * Turns the host sand of every column with layers into heavy mineral sand, from the top layer down to the first
     * block that is no host.
     *
     * @param chunk the chunk after its surface is built
     * @param seed world seed
     * @param probe reader for the biomes
     * @param seaLevel sea level of the world
     * @return true if a block was set
     */
    public boolean carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        BlockState heavy = ModBlocks.HEAVY_MINERAL_SAND.get().defaultBlockState();
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        ChunkPos pos = chunk.getPos();
        IntBinaryOperator biomes = biomes(probe);
        boolean[] coastal = new boolean[2];
        return ChunkColumns.forEach(pos, (localX, localZ, x, z) -> {
            if (!field.province(seed, x, z)) {
                return false;
            }
            if (!coastal[0]) {
                coastal[0] = true;
                coastal[1] = grid.nearOcean(seed, biomes, pos.getMinBlockX(), pos.getMinBlockZ(), pos.getMaxBlockX(),
                        pos.getMaxBlockZ());
            }
            if (!coastal[1]) {
                return false;
            }
            int ground = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ);
            if (!chunk.getBlockState(block.set(x, ground, z)).is(HOSTS)
                    || !chunk.getFluidState(block.set(x, ground + 1, z)).isEmpty()) {
                return false;
            }
            boolean placed = false;
            for (int depth : field.layers(seed, x, z, grid.at(seed, biomes, x, z), ground - seaLevel)) {
                if (!chunk.getBlockState(block.set(x, ground - depth, z)).is(HOSTS)) {
                    break;
                }
                chunk.setBlockState(block, heavy, false);
                placed = true;
            }
            return placed;
        });
    }
}
