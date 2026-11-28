package de.wirezat.realisticores.bogiron;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.MineralRoll;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.Climate;
import de.wirezat.realisticores.worldgen.IntRange;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.common.Tags;

/** Writes bog iron crusts with their clay layer, ochre soil and lake ore with its lake mud into a chunk. */
public final class BogCarver {
    private static final Set<Block> CRUST_HOSTS = Set.of(Blocks.GRASS_BLOCK, Blocks.DIRT, Blocks.COARSE_DIRT,
            Blocks.MUD, Blocks.PODZOL, Blocks.ROOTED_DIRT, Blocks.CLAY);
    private static final Set<Block> BED_HOSTS = Set.of(Blocks.CLAY, Blocks.SAND, Blocks.GRAVEL, Blocks.MUD,
            Blocks.DIRT);

    private final BogIronParams params;
    private final BogField field;
    private final BogHint hint;
    private final Map<String, ActiveMineral> minerals;

    /**
     * Creates the carver.
     *
     * @param params generation settings
     * @param minerals minerals of the deposit, each with its ore or replacement block
     */
    public BogCarver(BogIronParams params, List<ActiveMineral> minerals) {
        this.params = params;
        this.field = new BogField(params);
        this.hint = new BogHint(params.surface());
        this.minerals = minerals.stream().collect(Collectors.toMap(ActiveMineral::ore, Function.identity()));
    }

    /**
     * Gives the field rule the carver uses.
     *
     * @return the field rule
     */
    public BogField field() {
        return field;
    }

    /**
     * Gives the surface rule the carver uses.
     *
     * @return the surface rule
     */
    public BogHint hint() {
        return hint;
    }

    /**
     * Writes every bog iron column of a chunk.
     *
     * @param chunk the chunk after its surface is built
     * @param seed world seed
     * @param seaLevel sea level of the world
     * @return true if any block changed
     */
    public boolean carve(ChunkAccess chunk, long seed, int seaLevel) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        return ChunkColumns.forEach(chunk.getPos(), (localX, localZ, x, z) -> {
            Site site = site(chunk, pos, localX, localZ, x, z, seaLevel);
            return crust(chunk, pos, seed, x, z, site) || lakeBed(chunk, pos, seed, x, z, site);
        });
    }

    /**
     * Reads what the field rule needs to know about a column.
     *
     * @param chunk the chunk
     * @param pos reusable position
     * @param localX X within the chunk
     * @param localZ Z within the chunk
     * @param x world X
     * @param z world Z
     * @param seaLevel sea level of the world
     * @return the column
     */
    static Site site(ChunkAccess chunk, BlockPos.MutableBlockPos pos, int localX, int localZ, int x, int z,
            int seaLevel) {
        int ground = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ);
        int top = chunk.getHeight(Heightmap.Types.WORLD_SURFACE_WG, localX, localZ);
        int water = 0;
        while (ground + water < top && chunk.getFluidState(pos.set(x, ground + water + 1, z)).isSource()) {
            water++;
        }
        Holder<Biome> biome = chunk.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(ground),
                QuartPos.fromBlock(z));
        return new Site(ground, seaLevel, water, Climate.of(biome),
                biome.is(Tags.Biomes.IS_SWAMP) || biome.is(BiomeTags.IS_RIVER), biome.is(BiomeTags.IS_BEACH));
    }

    /**
     * Writes the crust of a column, the clay layer below it and the ochre soil above it.
     *
     * @return true if the column has a crust
     */
    private boolean crust(ChunkAccess chunk, BlockPos.MutableBlockPos pos, long seed, int x, int z, Site site) {
        Optional<IntRange> crust = field.crust(seed, x, z, site);
        if (crust.isEmpty()) {
            return false;
        }
        Optional<BlockState> crustBlock = block("bog_iron", "CRUST");
        boolean crustOn = minerals.containsKey("bog_iron") && minerals.get("bog_iron").enabled();
        int y = crust.get().max();
        for (; y >= crust.get().min() && CRUST_HOSTS.contains(chunk.getBlockState(pos.set(x, y, z)).getBlock());
                y--) {
            boolean grass = chunk.getBlockState(pos).is(Blocks.GRASS_BLOCK);
            Optional<BlockState> block = grass && crustOn
                    ? Optional.of(ModBlocks.GRASSY_BOG_IRON_ORE.get().defaultBlockState()) : crustBlock;
            block.ifPresent(state -> chunk.setBlockState(pos, state, false));
        }
        for (int k = 0; k < params.crust().subsoilDepth(); k++, y--) {
            BlockState old = chunk.getBlockState(pos.set(x, y, z));
            if (!CRUST_HOSTS.contains(old.getBlock()) || old.is(Blocks.GRASS_BLOCK)) {
                break;
            }
            chunk.setBlockState(pos, roll(seed, x, y, z, "SUBSOIL", Blocks.CLAY, "siderite", "vivianite"), false);
        }
        if (site.waterDepth() == 0 && hint.ochreSoil(seed, x, z, site.groundY() - crust.get().max())) {
            BlockState top = chunk.getBlockState(pos.set(x, site.groundY(), z));
            if (top.is(Blocks.GRASS_BLOCK)) {
                chunk.setBlockState(pos, ModBlocks.OCHRE_GRASS_BLOCK.get().defaultBlockState(), false);
            } else if (top.is(Blocks.DIRT)) {
                chunk.setBlockState(pos, ModBlocks.OCHRE_DIRT.get().defaultBlockState(), false);
            }
        }
        return true;
    }

    /**
     * Writes lake ore into the top of a lake bed and lake mud below it.
     *
     * @return true if the column holds lake ore
     */
    private boolean lakeBed(ChunkAccess chunk, BlockPos.MutableBlockPos pos, long seed, int x, int z, Site site) {
        if (!field.lakeBed(seed, x, z, site)) {
            return false;
        }
        int y = site.groundY();
        if (BED_HOSTS.contains(chunk.getBlockState(pos.set(x, y, z)).getBlock())) {
            BlockState ore = roll(seed, x, y, z, "LAKE_BED", Blocks.MUD, "wad");
            chunk.setBlockState(pos, ore.is(Blocks.MUD) ? block("lake_iron", "LAKE_BED")
                    .orElse(Blocks.MUD.defaultBlockState()) : ore, false);
        }
        for (int k = 1; k <= params.lake().mudDepth(); k++) {
            if (!BED_HOSTS.contains(chunk.getBlockState(pos.set(x, y - k, z)).getBlock())) {
                break;
            }
            chunk.setBlockState(pos, roll(seed, x, y - k, z, "LAKE_MUD", Blocks.MUD, "pyrite"), false);
        }
        return true;
    }

    /**
     * Rolls the minerals of a zone in order for one block.
     *
     * @param host block placed when no mineral hits
     * @param ores ore ids rolled in this order
     * @return the first mineral that hits, or the host
     */
    private BlockState roll(long seed, int x, int y, int z, String zone, Block host, String... ores) {
        for (String ore : ores) {
            ActiveMineral mineral = minerals.get(ore);
            if (mineral != null && MineralRoll.roll(seed, ore, x, y, z) < mineral.fraction()) {
                return BlockIds.state(mineral.blockFor(zone)).orElse(host.defaultBlockState());
            }
        }
        return host.defaultBlockState();
    }

    /**
     * Resolves the block a mineral places in a zone.
     *
     * @return its ore or replacement block, empty if it keeps the host
     */
    private Optional<BlockState> block(String ore, String zone) {
        return Optional.ofNullable(minerals.get(ore)).flatMap(mineral -> BlockIds.state(mineral.blockFor(zone)));
    }
}
