package de.wirezat.realisticores.saltpan;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.evaporite.EvaporiteGenerator;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.MineralRoll;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** Writes the salt pans into a chunk: a level crust over a thin gypsum layer, the ground brought to its height. */
public final class SaltPanCarver {
    private record GypsumOre(ActiveMineral mineral, BlockState block) {
    }

    private final SaltPanField field;
    private final PanArea area;
    private final List<ActiveMineral> minerals;
    private final List<GypsumOre> gypsumOres;

    /**
     * Creates the carver.
     *
     * @param params generation settings
     * @param area pan, level and coast rule with its caches
     * @param minerals minerals of the deposit, each with its ore or replacement block
     */
    public SaltPanCarver(SaltPanParams params, PanArea area, List<ActiveMineral> minerals) {
        this.field = new SaltPanField(params);
        this.area = area;
        this.minerals = minerals;
        this.gypsumOres = minerals.stream().filter(m -> m.zones().contains(SaltPan.PAN_GYPSUM))
                .flatMap(m -> BlockIds.state(m.blockFor(SaltPan.PAN_GYPSUM)).map(b -> new GypsumOre(m, b)).stream())
                .toList();
    }

    /**
     * Gives the field rule the carver uses.
     *
     * @return the field rule
     */
    public SaltPanField field() {
        return field;
    }

    /**
     * Gives the area rule the carver uses.
     *
     * @return the area rule
     */
    public PanArea area() {
        return area;
    }

    /**
     * Builds the field rule's view of a column from the original terrain.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @param groundY top solid block
     * @param water true if water stands on the ground
     * @return the column; biome, level and coast are read only inside a pan
     */
    public PanColumn column(long seed, TerrainProbe probe, int x, int z, int groundY, boolean water) {
        return column(seed, probe, x, z, groundY, water, water ? 0.0 : area.factor(seed, probe, x, z));
    }

    /**
     * Builds the field rule's view of a column whose pan factor is known.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @param groundY top solid block
     * @param water true if water stands on the ground
     * @param pan pan factor of the column, ignored where water stands
     * @return the column; biome, level and coast are read only inside a pan
     */
    private PanColumn column(long seed, TerrainProbe probe, int x, int z, int groundY, boolean water, double pan) {
        double factor = water ? 0.0 : pan;
        if (factor <= 0.0) {
            return new PanColumn(groundY, water, false, 0.0, groundY, false);
        }
        return new PanColumn(groundY, false, EvaporiteGenerator.dryAt(probe, x, z), factor,
                area.level(seed, probe, x, z), area.coast(seed, probe, x, z));
    }

    /**
     * Writes every pan column of a chunk: ground above the target height is taken away, a hollow below it is
     * filled; inside the crust edge the fill is gypsum, the crust lies on top and gypsum under it, on the bank the
     * fill is the ground itself.
     *
     * @param chunk the chunk after its surface is built
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param seaLevel sea level of the world
     * @return true if any block changed
     */
    public boolean carve(ChunkAccess chunk, long seed, TerrainProbe probe, int seaLevel) {
        ChunkPos pos = chunk.getPos();
        if (!area.nearDry(seed, probe, pos.getMiddleBlockX(), pos.getMiddleBlockZ())) {
            return false;
        }
        BlockState gypsum = ModBlocks.GYPSUM.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        double[] factors = area.factors(seed, probe, pos);
        return ChunkColumns.forEach(pos, (localX, localZ, x, z) -> {
            int ground = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ);
            boolean water = !chunk.getFluidState(block.set(x, ground + 1, z)).isEmpty();
            PanColumn column = column(seed, probe, x, z, ground, water, factors[localX * 16 + localZ]);
            if (!field.levelled(column)) {
                return false;
            }
            int top = field.top(column);
            if (!fits(chunk, block, x, z, ground, top)) {
                return false;
            }
            Optional<SaltPanField.Crust> crust = field.crust(seed, x, z, column);
            BlockState fill = crust.isPresent() ? gypsum : chunk.getBlockState(block.set(x, ground, z));
            for (int y = ground + 1; chunk.getBlockState(block.set(x, y, z)).canBeReplaced()
                    && !chunk.getBlockState(block).isAir(); y++) {
                chunk.setBlockState(block, air, false);
            }
            for (int y = ground; y > top; y--) {
                chunk.setBlockState(block.set(x, y, z), air, false);
            }
            for (int y = ground + 1; y <= top; y++) {
                chunk.setBlockState(block.set(x, y, z), crust.isPresent() ? gypsum(seed, gypsum, x, y, z) : fill,
                        false);
            }
            if (crust.isEmpty()) {
                return top != ground;
            }
            crustBlock(seed, x, z, crust.get().inland())
                    .ifPresent(state -> chunk.setBlockState(block.set(x, top, z), state, false));
            for (int y = top - 1; y >= top - crust.get().gypsum(); y--) {
                if (!host(chunk.getBlockState(block.set(x, y, z)))) {
                    break;
                }
                chunk.setBlockState(block, gypsum(seed, gypsum, x, y, z), false);
            }
            return true;
        });
    }

    /**
     * Picks the block of one gypsum position under the crust: the first gypsum ore that hits, else gypsum.
     *
     * @param seed world seed
     * @param gypsum the gypsum block
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return ore or gypsum block
     */
    private BlockState gypsum(long seed, BlockState gypsum, int x, int y, int z) {
        for (GypsumOre ore : gypsumOres) {
            if (MineralRoll.roll(seed, ore.mineral().ore(), x, y, z) < ore.mineral().fraction()) {
                return ore.block();
            }
        }
        return gypsum;
    }

    /**
     * Tells whether a column may be brought to the crust height: everything taken away must be ground or rock,
     * everything filled must be air or plants.
     *
     * @param chunk the chunk
     * @param block reusable position
     * @param x world X
     * @param z world Z
     * @param ground top solid block
     * @param top Y of the crust
     * @return true if the column can be levelled
     */
    private static boolean fits(ChunkAccess chunk, BlockPos.MutableBlockPos block, int x, int z, int ground, int top) {
        for (int y = top + 1; y <= ground; y++) {
            if (!host(chunk.getBlockState(block.set(x, y, z)))) {
                return false;
            }
        }
        for (int y = ground + 1; y <= top; y++) {
            BlockState state = chunk.getBlockState(block.set(x, y, z));
            if (!state.canBeReplaced() || !state.getFluidState().isEmpty()) {
                return false;
            }
        }
        return host(chunk.getBlockState(block.set(x, Math.min(top, ground), z)));
    }

    /**
     * Picks the crust block of a column: a minor ore inside its patches, else the salt crust; ores whose block
     * cannot be found are skipped.
     *
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param inland true for an inland pan
     * @return the block, empty if the crust keeps the ground
     */
    private Optional<BlockState> crustBlock(long seed, int x, int z, boolean inland) {
        String zone = inland ? SaltPan.CRUST_INLAND : SaltPan.CRUST;
        for (ActiveMineral mineral : minerals) {
            if (!mineral.zones().contains(zone)) {
                continue;
            }
            if (mineral.fraction() >= 1.0 || field.patch(seed, mineral.ore(), x, z, mineral.fraction())) {
                Optional<BlockState> state = BlockIds.state(mineral.blockFor(zone));
                if (state.isPresent()) {
                    return state;
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Tells whether a block is ground or rock that the pan may take away or turn into gypsum.
     *
     * @param state the block
     * @return true for sand, dirt, terracotta and base stone
     */
    private static boolean host(BlockState state) {
        return state.is(BlockTags.SAND) || state.is(BlockTags.DIRT) || state.is(BlockTags.TERRACOTTA)
                || state.is(BlockTags.BASE_STONE_OVERWORLD);
    }
}
