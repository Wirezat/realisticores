package de.wirezat.realisticores.evaporite;

import de.wirezat.realisticores.ModBlocks;
import de.wirezat.realisticores.ore.ActiveMineral;
import de.wirezat.realisticores.ore.BlockIds;
import de.wirezat.realisticores.ore.MineralRoll;
import de.wirezat.realisticores.worldgen.ChunkColumns;
import de.wirezat.realisticores.worldgen.NoiseRank;
import de.wirezat.realisticores.worldgen.TerrainProbe;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;

/** Writes the evaporite basins into a chunk: the layered sequence, salt domes, cap rock and emerald veins. */
public final class EvaporiteCarver {
    private static final long OUTCROP_SALT = 0x4556434F55544CL;
    private static final double OUTCROP_WAVELENGTH = 6.0;

    private record OreBlock(ActiveMineral mineral, BlockState block) {
    }

    private final EvaporiteParams params;
    private final EvaporiteGenerator generator;
    private final EvaporiteShape shape;
    private final List<ActiveMineral> minerals;

    /**
     * Creates the carver.
     *
     * @param params generation settings
     * @param generator source of the basins
     * @param minerals minerals of the deposit, each with its ore or replacement block
     */
    public EvaporiteCarver(EvaporiteParams params, EvaporiteGenerator generator, List<ActiveMineral> minerals) {
        this.params = params;
        this.generator = generator;
        this.shape = new EvaporiteShape(params);
        this.minerals = minerals;
    }

    /**
     * Gives the zone rule of the carver.
     *
     * @return the shape
     */
    public EvaporiteShape shape() {
        return shape;
    }

    /**
     * Writes every basin that touches a chunk.
     *
     * @param chunk the chunk after its surface is built
     * @param seed world seed
     * @param probe reader for the original terrain and biomes
     * @return true if any block changed
     */
    public boolean carve(ChunkAccess chunk, long seed, TerrainProbe probe) {
        ChunkPos pos = chunk.getPos();
        List<Evaporite> basins = generator.basinsNear(seed, probe, pos.getMinBlockX(), pos.getMinBlockZ(),
                pos.getMaxBlockX(), pos.getMaxBlockZ());
        if (basins.isEmpty()) {
            return false;
        }
        Map<Zone, List<OreBlock>> ores = oreBlocks();
        BlockPos.MutableBlockPos block = new BlockPos.MutableBlockPos();
        return ChunkColumns.forEach(pos, (localX, localZ, x, z) -> {
            int ground = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, localX, localZ);
            boolean changed = false;
            for (Evaporite b : basins) {
                boolean dry = nearDome(b, x, z) && EvaporiteGenerator.dryAt(probe, x, z);
                EvaporiteShape.Column column = shape.column(b, x, z, ground, dry);
                int top = Math.min(column.top(), chunk.getMaxBuildHeight() - 1);
                int bottom = Math.max(column.bottom(), chunk.getMinBuildHeight());
                for (int y = top; y >= bottom; y--) {
                    Optional<Zone> zone = column.zone(y);
                    if (zone.isEmpty()) {
                        continue;
                    }
                    BlockState old = chunk.getBlockState(block.set(x, y, z));
                    boolean surface = (zone.get().domeSalt() || capRock(zone.get())) && soil(old);
                    if (!old.is(BlockTags.BASE_STONE_OVERWORLD) && !surface) {
                        continue;
                    }
                    chunk.setBlockState(block, place(seed, ores.get(zone.get()), zone.get(), x, y, z), false);
                    changed = true;
                }
                changed |= outcrop(chunk, block, seed, column, x, z, ground);
            }
            return changed;
        });
    }

    /**
     * Turns the ground over a cap rock just below the surface into gypsum patches.
     *
     * @param chunk the chunk
     * @param block reusable position
     * @param seed world seed
     * @param column zones of the column
     * @param x world X
     * @param z world Z
     * @param ground top solid block of the column
     * @return true if any block changed
     */
    private boolean outcrop(ChunkAccess chunk, BlockPos.MutableBlockPos block, long seed,
            EvaporiteShape.Column column, int x, int z, int ground) {
        int capTop = column.capTop();
        if (capTop < ground - 1 || capTop >= ground
                || NoiseRank.rank(seed ^ OUTCROP_SALT, x, z, OUTCROP_WAVELENGTH) >= params.surface().capOutcrop()) {
            return false;
        }
        boolean changed = false;
        for (int y = capTop + 1; y <= ground; y++) {
            if (soil(chunk.getBlockState(block.set(x, y, z)))) {
                chunk.setBlockState(block, ModBlocks.GYPSUM.get().defaultBlockState(), false);
                changed = true;
            }
        }
        return changed;
    }

    /**
     * Tells whether a column lies within reach of a dome, where its biome matters.
     *
     * @param b the basin
     * @param x world X
     * @param z world Z
     * @return true near a dome
     */
    private static boolean nearDome(Evaporite b, int x, int z) {
        return b.domes().stream().anyMatch(d -> Math.hypot(x - d.x(), z - d.z()) <= d.radius() * 1.2);
    }

    /**
     * Tells whether a zone is part of the cap rock.
     *
     * @param zone the zone
     * @return true for the three cap zones
     */
    private static boolean capRock(Zone zone) {
        return zone == Zone.CAP_ANHYDRITE || zone == Zone.CAP_GYPSUM || zone == Zone.CAP_CALCITE;
    }

    /**
     * Tells whether a block is loose ground or desert rock that an outcrop may replace.
     *
     * @param state the block
     * @return true for sand, dirt, terracotta and sandstone
     */
    private static boolean soil(BlockState state) {
        return state.is(BlockTags.SAND) || state.is(BlockTags.DIRT) || state.is(BlockTags.TERRACOTTA)
                || state.is(Blocks.SANDSTONE) || state.is(Blocks.RED_SANDSTONE);
    }

    /**
     * Picks the block of a zone at a position; each ore keeps its share although earlier ores take blocks.
     *
     * @param seed world seed
     * @param ores ore blocks of the zone
     * @param zone the zone
     * @param x world X
     * @param y world Y
     * @param z world Z
     * @return the ore block, or the rock of the zone
     */
    private static BlockState place(long seed, List<OreBlock> ores, Zone zone, int x, int y, int z) {
        double taken = 0.0;
        for (OreBlock ore : ores) {
            double share = ore.mineral().fraction();
            double left = Math.min(1.0, share / Math.max(1e-9, 1.0 - taken));
            if (MineralRoll.roll(seed, ore.mineral().ore(), x, y, z) < left) {
                return ore.block();
            }
            taken += share;
        }
        return rock(zone);
    }

    /**
     * Gives the rock of a zone.
     *
     * @param zone the zone
     * @return its rock block
     */
    static BlockState rock(Zone zone) {
        return switch (zone) {
            case CARBONATE, CAP_CALCITE, EMERALD_VEIN -> Blocks.CALCITE.defaultBlockState();
            case SULFATE, CAP_ANHYDRITE -> ModBlocks.ANHYDRITE.get().defaultBlockState();
            case SALT, POTASH, DOME_SALT, DOME_POTASH -> ModBlocks.ROCK_SALT.get().defaultBlockState();
            case CAP_GYPSUM -> ModBlocks.GYPSUM.get().defaultBlockState();
            case BLACK_SHALE, VEIN_HALO -> ModBlocks.BLACK_SHALE.get().defaultBlockState();
        };
    }

    /**
     * Resolves the ore blocks of every zone once per chunk.
     *
     * @return ore blocks per zone
     */
    private Map<Zone, List<OreBlock>> oreBlocks() {
        Map<Zone, List<OreBlock>> byZone = new EnumMap<>(Zone.class);
        for (Zone zone : Zone.values()) {
            List<OreBlock> list = new ArrayList<>();
            for (ActiveMineral mineral : minerals) {
                if (mineral.zones().contains(zone.name())) {
                    BlockIds.state(mineral.blockFor(zone.name()))
                            .ifPresent(state -> list.add(new OreBlock(mineral, state)));
                }
            }
            byZone.put(zone, list);
        }
        return byZone;
    }
}
