package de.wirezat.realisticores.laterite;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.MineralRoll;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** Writes the laterite profile of every plateau column into a chunk: red soil, crust, ore zone and saprolite. */
public final class LateriteCarver {
    private static final Set<Block> SOIL_HOSTS = Set.of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT,
            Blocks.PODZOL, Blocks.ROOTED_DIRT, Blocks.CLAY, Blocks.SAND);
    private static final String PROMETHEUM = "prometheum";
    private static final Set<Block> DIRT = Set.of(Blocks.DIRT, Blocks.COARSE_DIRT, Blocks.PODZOL, Blocks.ROOTED_DIRT);

    /** Tells whether an ophiolite massif lies under a column. */
    @FunctionalInterface
    public interface MassifLookup {
        /**
         * Looks a column up.
         *
         * @param seed world seed
         * @param probe reader for the original terrain and biomes
         * @param x world X
         * @param z world Z
         * @return true over a massif
         */
        boolean overMassif(long seed, TerrainProbe probe, int x, int z);
    }

    private final LateriteField field;
    private final Plateau plateau;
    private final MassifLookup massifs;
    private final Map<String, ActiveMineral> minerals;

    /**
     * Creates the carver.
     *
     * @param params generation settings
     * @param minerals minerals of the deposit, each with its ore or replacement block
     * @param plateau plateau rule with its caches
     * @param massifs finds the massifs under columns; null while the ophiolite deposit is off
     */
    public LateriteCarver(LateriteParams params, List<ActiveMineral> minerals, Plateau plateau, MassifLookup massifs) {
        this.field = new LateriteField(params);
        this.plateau = plateau;
        this.massifs = massifs;
        this.minerals = minerals.stream().collect(Collectors.toMap(ActiveMineral::ore, Function.identity()));
    }

    /**
     * Gives the field rule the carver uses.
     *
     * @return the field rule
     */
    public LateriteField field() {
        return field;
    }

    /**
     * Tells whether an ore of the deposit is switched on.
     *
     * @param ore ore id
     * @return true if the ore places itself rather than a replacement
     */
    public boolean oreOn(String ore) {
        return minerals.containsKey(ore) && minerals.get(ore).enabled();
    }

    /**
     * Tells whether a column is flat high tropical ground.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @return true if the column counts as plateau
     */
    boolean plateauAt(long seed, TerrainProbe probe, int x, int z) {
        return Plateau.tropical(probe, x, z) && plateau.flat(seed, probe, x, z);
    }

    /**
     * Builds the field rule's view of a column from the original terrain.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @param groundY top solid block of the column
     * @param water true if water stands on the ground
     * @return the column
     */
    public Column column(long seed, TerrainProbe probe, int x, int z, int groundY, boolean water) {
        return column(seed, probe, x, z, groundY, water, plateau.factor(seed, probe, x, z));
    }

    /**
     * Builds the field rule's view of a column whose taper factor is known.
     *
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param z world Z
     * @param groundY top solid block of the column
     * @param water true if water stands on the ground
     * @param factor taper factor of the plateau at the column
     * @return the column
     */
    private Column column(long seed, TerrainProbe probe, int x, int z, int groundY, boolean water, double factor) {
        boolean nickel = factor > 0.0 && massifs != null && massifs.overMassif(seed, probe, x, z);
        return new Column(groundY, water, factor, nickel);
    }

    /**
     * Writes every laterite column of a chunk.
     *
     * @param chunk the chunk after its surface is built
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @return true if any block changed
     */
    public boolean carve(ChunkAccess chunk, long seed, TerrainProbe probe) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Palette blocks = new Palette();
        double[] factors = plateau.factors(seed, probe, chunk.getPos());
        return ChunkColumns.forEach(chunk.getPos(), (localX, localZ, x, z) -> {
            double factor = factors[localX * 16 + localZ];
            if (factor <= 0.0) {
                return false;
            }
            int ground = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ);
            boolean water = !chunk.getFluidState(pos.set(x, ground + 1, z)).isEmpty();
            return field.profile(seed, x, z, column(seed, probe, x, z, ground, water, factor))
                    .map(profile -> write(chunk, pos, seed, x, z, ground, profile, blocks,
                            jungle(probe, x, ground, z)))
                    .orElse(false);
        });
    }

    /**
     * Tells whether prometheum root soil can form in a column: the mineral is placed and the ground is jungle.
     *
     * @param probe reader for the original terrain and biomes
     * @param x world X
     * @param ground top solid block of the column
     * @param z world Z
     * @return true if the soil of the column rolls for root soil
     */
    private boolean jungle(TerrainProbe probe, int x, int ground, int z) {
        return minerals.containsKey(PROMETHEUM)
                && probe.biome(x, ground, z).map(biome -> biome.is(BiomeTags.IS_JUNGLE)).orElse(false);
    }

    /** Blocks resolved once per chunk. */
    private final class Palette {
        private final Optional<BlockState> crust = block("laterite_iron", "CRUST");
        private final BlockState coarse = Blocks.COARSE_DIRT.defaultBlockState();
        private final BlockState mottled = ModBlocks.MOTTLED_CLAY.get().defaultBlockState();
        private final BlockState saprolite = ModBlocks.SAPROLITE.get().defaultBlockState();
        private final BlockState serpentine = ModBlocks.SERPENTINE_SAPROLITE.get().defaultBlockState();
        private final BlockState dirt = ModBlocks.LATERITE_DIRT.get().defaultBlockState();
        private final BlockState grass = ModBlocks.LATERITE_GRASS_BLOCK.get().defaultBlockState();
        private final BlockState limonite = block("nickel_limonite", "LIMONITE").orElse(mottled);
    }

    /**
     * Writes the profile of one column from the surface down, stopping at the first block that is neither soil
     * nor rock.
     *
     * @param chunk the chunk
     * @param pos reusable position
     * @param seed world seed
     * @param x world X
     * @param z world Z
     * @param ground top solid block of the column
     * @param p the profile of the column
     * @param b blocks resolved for this chunk
     * @param jungle true if the soil rolls for prometheum root soil
     * @return true if any block changed
     */
    private boolean write(ChunkAccess chunk, BlockPos.MutableBlockPos pos, long seed, int x, int z, int ground,
            Profile p, Palette b, boolean jungle) {
        boolean changed = false;
        for (int y = ground; y > p.saproliteBottom(); y--) {
            BlockState old = chunk.getBlockState(pos.set(x, y, z));
            if (!SOIL_HOSTS.contains(old.getBlock()) && !old.is(BlockTags.BASE_STONE_OVERWORLD)) {
                break;
            }
            Optional<BlockState> next;
            if (y > p.crustTop()) {
                next = old.is(Blocks.GRASS_BLOCK) ? Optional.of(b.grass)
                        : DIRT.contains(old.getBlock()) || old.is(ModBlocks.SERPENTINITE.get())
                        ? Optional.of(jungle ? roll(seed, x, y, z, "ROOT_SOIL", b.dirt, PROMETHEUM) : b.dirt)
                        : Optional.empty();
            } else if (y >= p.crustBottom()) {
                next = b.crust.isPresent()
                        ? Optional.of(roll(seed, x, y, z, "CRUST", b.coarse, "laterite_iron"))
                        : b.crust;
            } else if (y > p.oreBottom()) {
                next = Optional.of(p.nickel() ? roll(seed, x, y, z, "LIMONITE", b.limonite, "asbolane")
                        : p.lens() ? roll(seed, x, y, z, "BAUXITE", b.mottled, "bauxite") : b.mottled);
            } else if (y > p.mottledBottom()) {
                next = Optional.of(b.mottled);
            } else {
                next = Optional.of(p.nickel() ? roll(seed, x, y, z, "NICKEL_SAPROLITE", b.serpentine, "garnierite")
                        : b.saprolite);
            }
            if (next.isPresent() && next.get() != old) {
                chunk.setBlockState(pos, next.get(), false);
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Rolls one mineral of a zone for a block.
     *
     * @param seed world seed
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @param zone zone the block lies in
     * @param host block placed when the mineral misses
     * @param ore ore id
     * @return the mineral's ore or replacement block when it hits, otherwise the host
     */
    private BlockState roll(long seed, int x, int y, int z, String zone, BlockState host, String ore) {
        ActiveMineral mineral = minerals.get(ore);
        if (mineral != null && MineralRoll.roll(seed, ore, x, y, z) < mineral.fractionFor(zone)) {
            return BlockIds.state(mineral.blockFor(zone)).orElse(host);
        }
        return host;
    }

    /**
     * Resolves the block a mineral places in a zone.
     *
     * @param ore ore id
     * @param zone zone name
     * @return its ore or replacement block, empty if it keeps the host
     */
    private Optional<BlockState> block(String ore, String zone) {
        return Optional.ofNullable(minerals.get(ore)).flatMap(mineral -> BlockIds.state(mineral.blockFor(zone)));
    }
}
